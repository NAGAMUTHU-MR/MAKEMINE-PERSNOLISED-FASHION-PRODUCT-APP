# Download Gradle wrapper files
$gradleVersion = "8.0"
$gradleUrl = "https://github.com/gradle/gradle/archive/refs/tags/v${gradleVersion}.zip"
$tempFile = "${env:TEMP}\gradle-${gradleVersion}.zip"
$extractPath = "${env:TEMP}\gradle-${gradleVersion}"

# Download Gradle distribution
Write-Host "Downloading Gradle ${gradleVersion}..."
Invoke-WebRequest -Uri $gradleUrl -OutFile $tempFile

# Extract the downloaded file
Write-Host "Extracting Gradle..."
Expand-Archive -Path $tempFile -DestinationPath $extractPath -Force

# Copy wrapper files
$gradleDir = "${extractPath}\gradle-${gradleVersion}"
$wrapperSrc = Join-Path $gradleDir "gradle\wrapper"
$wrapperDst = ".\gradle\wrapper"

Write-Host "Setting up Gradle wrapper..."
if (-not (Test-Path $wrapperDst)) {
    New-Item -ItemType Directory -Path $wrapperDst -Force | Out-Null
}

# Copy wrapper files
Copy-Item -Path "${wrapperSrc}\*" -Destination $wrapperDst -Force

# Create or update gradle-wrapper.properties
$wrapperProps = @"
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-${gradleVersion}-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
"@

Set-Content -Path "${wrapperDst}\gradle-wrapper.properties" -Value $wrapperProps

Write-Host "Gradle wrapper setup complete!"
Write-Host "Now you can run: .\gradlew tasks"
