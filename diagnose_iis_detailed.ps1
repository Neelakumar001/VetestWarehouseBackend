Import-Module WebAdministration

$siteName = "Vetest_API"

Write-Host "=== IIS Site Diagnostics for $siteName ===" -ForegroundColor Cyan

# 1. Check Site Bindings and Status
$site = Get-Website -Name $siteName -ErrorAction SilentlyContinue
if (-not $site) {
    Write-Host "ERROR: Site '$siteName' not found!" -ForegroundColor Red
    return
}
Write-Host "Site Name: $($site.Name)"
Write-Host "State: $($site.state)"
$bindings = $site.bindings.Collection | ForEach-Object { $_.bindingInformation }
Write-Host "Bindings: $($bindings -join ', ')"
Write-Host "Physical Path: $($site.PhysicalPath)"

# 2. Check Authentication Settings
Write-Host "`n=== Authentication Settings ===" -ForegroundColor Cyan
$authSections = @(
    "anonymousAuthentication",
    "windowsAuthentication",
    "basicAuthentication",
    "digestAuthentication"
)
foreach ($section in $authSections) {
    try {
        $prop = Get-WebConfigurationProperty -Filter "system.webServer/security/authentication/$section" -Name "enabled" -PSPath "IIS:\sites\$siteName"
        Write-Host "$($section) Enabled: $($prop.Value)"
    } catch {
        Write-Host "Could not query $($section) : $($_.Exception.Message)" -ForegroundColor Yellow
    }
}

# 3. Check Authorization Rules
Write-Host "`n=== Authorization Rules ===" -ForegroundColor Cyan
try {
    $rules = Get-WebConfiguration -Filter "system.webServer/security/authorization/*" -PSPath "IIS:\sites\$siteName"
    if ($rules) {
        $rules | Format-Table -AutoSize
    } else {
        Write-Host "No explicit authorization rules found at site level."
    }
} catch {
    Write-Host "Could not query authorization rules : $($_.Exception.Message)" -ForegroundColor Yellow
}

# 4. Check ARR Proxy Config
Write-Host "`n=== ARR Proxy Configuration ===" -ForegroundColor Cyan
try {
    $proxy = Get-WebConfiguration -Filter "system.webServer/proxy" -PSPath "MACHINE/WEBROOT/APPHOST"
    Write-Host "Proxy Enabled: $($proxy.enabled)"
    Write-Host "Reverse Rewrite Host In Response Headers: $($proxy.reverseRewriteHostInResponseHeaders)"
    Write-Host "Timeout: $($proxy.timeout)"
    Write-Host "Keep Alive: $($proxy.keepAlive)"
} catch {
    Write-Host "Could not query ARR Proxy Configuration : $($_.Exception.Message)" -ForegroundColor Yellow
}

# 5. Check URL Rewrite Rules
Write-Host "`n=== URL Rewrite Rules ===" -ForegroundColor Cyan
try {
    $rules = Get-WebConfiguration -Filter "system.webServer/rewrite/rules/*" -PSPath "IIS:\sites\$siteName"
    if ($rules) {
        foreach ($rule in $rules) {
            Write-Host "Rule Name: $($rule.Name)"
            Write-Host "  Pattern: $($rule.Match.Url)"
            Write-Host "  Action Type: $($rule.Action.Type)"
            Write-Host "  Action URL: $($rule.Action.Url)"
        }
    } else {
        Write-Host "No URL rewrite rules found."
    }
} catch {
    Write-Host "Could not query Rewrite Rules : $($_.Exception.Message)" -ForegroundColor Yellow
}
