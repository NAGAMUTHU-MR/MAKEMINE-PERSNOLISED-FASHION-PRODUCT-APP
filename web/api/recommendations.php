<?php
header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');

// Simple mock recommender using local JSON. In production, replace with DB-driven logic.
$root = dirname(__DIR__);
$dataFile = $root . DIRECTORY_SEPARATOR . 'recommendations' . DIRECTORY_SEPARATOR . 'sample-data.json';

if (!file_exists($dataFile)) {
  echo json_encode([]);
  exit;
}

$json = json_decode(file_get_contents($dataFile), true);
$catalog = $json['catalog'] ?? [];
$trending = $json['trending'] ?? [];

// Inputs: categories (comma-separated)
$categoriesParam = isset($_GET['categories']) ? trim($_GET['categories']) : '';
$categories = array_filter(array_map('strtolower', array_map('trim', explode(',', $categoriesParam))));

$results = [];
if (!empty($categories)) {
  // Content-based: score by category overlap + rating + trendingScore
  foreach ($catalog as $p) {
    $pcats = array_map('strtolower', $p['categories'] ?? []);
    $overlap = count(array_intersect($categories, $pcats));
    if ($overlap > 0) {
      $score = $overlap * 2 + ($p['rating'] ?? 0) * 0.3 + ($p['trendingScore'] ?? 0) * 0.02;
      $p['score'] = $score;
      $results[] = $p;
    }
  }
  usort($results, function($a, $b) { return $b['score'] <=> $a['score']; });
  // keep top 12
  $results = array_slice($results, 0, 12);
} else {
  // Fallback: trending (or top-rated from catalog if trending empty)
  if (!empty($trending)) {
    $results = $trending;
  } else {
    usort($catalog, function($a, $b) { return ($b['rating'] ?? 0) <=> ($a['rating'] ?? 0); });
    $results = array_slice($catalog, 0, 12);
  }
}

echo json_encode(array_values($results));
