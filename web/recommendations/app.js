const API_URL = '../api/recommendations.php'; // change if you host elsewhere

const state = {
  useUserActivity: true,
  userActivity: {
    // Example of captured user signals; replace with real app data or persist in localStorage
    viewedCategories: JSON.parse(localStorage.getItem('mk_viewed_categories') || '[]'),
    purchasedCategories: JSON.parse(localStorage.getItem('mk_purchased_categories') || '[]'),
  },
};

const el = {
  grid: document.getElementById('recGrid'),
  empty: document.getElementById('recEmpty'),
  loading: document.getElementById('recLoading'),
  toggle: document.getElementById('toggleUserMode'),
  btnOpen: document.getElementById('btnOpenRecs'),
  year: document.getElementById('year'),
};

document.addEventListener('DOMContentLoaded', () => {
  el.year.textContent = new Date().getFullYear();
  el.toggle.checked = state.useUserActivity;

  el.toggle.addEventListener('change', () => {
    state.useUserActivity = el.toggle.checked;
    fetchAndRender();
  });

  el.btnOpen.addEventListener('click', () => {
    window.scrollTo({ top: document.querySelector('.rec-section').offsetTop - 10, behavior: 'smooth' });
    fetchAndRender();
  });

  // Initial load so the page shows content
  fetchAndRender();
});

async function fetchAndRender() {
  showLoading(true);
  try {
    const params = new URLSearchParams();
    if (state.useUserActivity) {
      const cats = [...new Set([...(state.userActivity.viewedCategories||[]), ...(state.userActivity.purchasedCategories||[])])];
      if (cats.length) params.set('categories', cats.join(','));
    }

    let res = await fetch(`${API_URL}${params.toString() ? '?' + params.toString() : ''}`);
    if (!res.ok) throw new Error('API failed');
    let data = await res.json();

    // Fallback to local sample data if API returns nothing
    if (!Array.isArray(data) || data.length === 0) {
      const local = await fetch('./sample-data.json').then(r => r.json());
      data = local.trending || [];
    }

    renderProducts(data);
  } catch (e) {
    console.warn('Falling back to sample data:', e.message);
    const local = await fetch('./sample-data.json').then(r => r.json());
    const data = local.trending || [];
    renderProducts(data);
  } finally {
    showLoading(false);
  }
}

function renderProducts(products) {
  el.grid.innerHTML = '';
  if (!products || !products.length) {
    el.empty.classList.remove('hidden');
    return;
  }
  el.empty.classList.add('hidden');

  const frag = document.createDocumentFragment();
  products.forEach(p => frag.appendChild(productCard(p)));
  el.grid.appendChild(frag);
}

function productCard(p) {
  const card = document.createElement('article');
  card.className = 'card';
  card.innerHTML = `
    ${p.badge ? `<span class="badge">${p.badge}</span>` : ''}
    <img class="card-img" src="${p.image}" alt="${escapeHtml(p.name)}" loading="lazy" />
    <div class="card-body">
      <h3 class="card-title">${escapeHtml(p.name)}</h3>
      <div class="rating">${'★'.repeat(Math.round(p.rating || 0))}${'☆'.repeat(5 - Math.round(p.rating || 0))} <span style="color:#6b7280">(${(p.rating||0).toFixed(1)})</span></div>
      <div class="card-price">₹${Number(p.price).toLocaleString('en-IN')}</div>
      <div class="card-actions">
        <button class="btn btn-cart" data-id="${p.id}">Add to Cart</button>
      </div>
    </div>`;

  const btn = card.querySelector('.btn-cart');
  btn.addEventListener('click', () => addToCart(p));
  return card;
}

function addToCart(p) {
  const cart = JSON.parse(localStorage.getItem('mk_cart') || '[]');
  const idx = cart.findIndex(i => i.id === p.id);
  if (idx >= 0) cart[idx].qty += 1; else cart.push({ id: p.id, name: p.name, price: p.price, image: p.image, qty: 1 });
  localStorage.setItem('mk_cart', JSON.stringify(cart));
  // visual feedback
  alert(`Added to cart: ${p.name}`);
}

function showLoading(flag) {
  el.loading.classList.toggle('hidden', !flag);
}

function escapeHtml(str) {
  return String(str).replace(/[&<>"']/g, s => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;','\'':'&#039;'}[s]));
}
