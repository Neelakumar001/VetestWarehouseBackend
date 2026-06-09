Import-Module WebAdministration

Write-Host "--- IIS Websites and Bindings ---"
Get-Website | ForEach-Object {
    $siteName = $_.Name
    $bindings = $_.bindings.Collection | ForEach-Object { $_.bindingInformation }
    Write-Host "Site: $siteName | Bindings: $($bindings -join ', ')"
}

Write-Host "`n--- Checking configuration for port 8099 ---"
$site = Get-Website | Where-Object { $_.bindings.Collection.bindingInformation -like "*8099*" } | Select-Object -First 1

if ($site) {
    $siteName = $site.Name
    Write-Host "Found Site for 8099: $siteName"
    
    # Check Anonymous Auth
    $anonAuth = Get-WebConfigurationProperty -Filter "system.webServer/security/authentication/anonymousAuthentication" -Name "enabled" -PSPath "IIS:\sites\$siteName"
    Write-Host "Anonymous Authentication Enabled: $($anonAuth.Value)"

    # Check Windows Auth
    $winAuth = Get-WebConfigurationProperty -Filter "system.webServer/security/authentication/windowsAuthentication" -Name "enabled" -PSPath "IIS:\sites\$siteName"
    Write-Host "Windows Authentication Enabled: $($winAuth.Value)"
} else {
    Write-Host "No website found bound to port 8099!"
}

Write-Host "`n--- ARR Proxy Configuration ---"
try {
    $proxy = Get-WebConfigurationProperty -PSPath 'MACHINE/WEBROOT/APPHOST' -Filter "system.webServer/proxy" -Name "enabled"
    Write-Host "ARR Proxy Enabled: $($proxy.Value)"
} catch {
    Write-Host "Could not query ARR Proxy: $_"
}
