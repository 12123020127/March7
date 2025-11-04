<#
概要：辅助脚本 - 下载正确的 gradle-wrapper-8.6.jar 到 gradle\wrapper\gradle-wrapper.jar
用途：当项目缺少 gradle-wrapper.jar 时，运行此脚本可从 Maven Central 获取并写入到项目目录
依赖：PowerShell 可访问网络；请以项目 backend 目录为工作目录运行

示例：在 PowerShell 中运行
  cd "C:\Users\Baiji\source\repos\SillyTavernchat Break Rebuild\backend"
  .\bootstrap-wrapper.ps1
#>

Param()

Write-Host "确保当前目录为 backend 项目目录（将写入 gradle\wrapper\gradle-wrapper.jar）..."
$destDir = Join-Path -Path (Get-Location) -ChildPath "gradle\wrapper"
if (-not (Test-Path $destDir)) {
  New-Item -ItemType Directory -Path $destDir -Force | Out-Null
}
$destFile = Join-Path $destDir "gradle-wrapper.jar"
$sourceUrl = 'https://repo1.maven.org/maven2/org/gradle/gradle-wrapper/8.6/gradle-wrapper-8.6.jar'

Write-Host "Downloading gradle wrapper from $sourceUrl ..."
try {
  Invoke-WebRequest -Uri $sourceUrl -OutFile $destFile -UseBasicParsing -ErrorAction Stop
  Write-Host "Downloaded to $destFile"
} catch {
  Write-Error "下载失败：$($_.Exception.Message)"
  exit 1
}

Write-Host "检查 MANIFEST.MF 是否存在于 jar 中..."
Add-Type -AssemblyName System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::OpenRead($destFile)
$entry = $z.Entries | Where-Object { $_.FullName -eq 'META-INF/MANIFEST.MF' }
if ($entry) {
  $r = $entry.Open()
  $sr = New-Object System.IO.StreamReader($r)
  $manifest = $sr.ReadToEnd()
  Write-Host "MANIFEST content:`n$manifest"
} else {
  Write-Warning "MANIFEST.MF 未在 jar 中找到（jar 可能不完整或非 wrapper jar）。"
}

Write-Host "完成。现在请确保已安装 Java 21 并设置 JAVA_HOME，然后运行 .\gradlew.bat build" -ForegroundColor Green
