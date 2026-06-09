Import-Module WebAdministration

# 1. Find the IIS site name bound to port 8099
$site = Get-Website | Where-Object { $_.bindings.Collection.bindingInformation -like "*:8099:*" } | Select-Object -First 1

if ($site) {
    $siteName = $site.Name
    Write-Host "Found API site in IIS: $siteName"

    # 2. Enable Anonymous Authentication
    Set-WebConfigurationProperty -Filter "system.webServer/security/authentication/anonymousAuthentication" -Name "enabled" -Value $true -PSPath "IIS:\sites\$siteName"
    Write-Host "Anonymous Authentication enabled for $siteName."

    # 3. Disable Windows Authentication (to avoid conflicts on public endpoints)
    Set-WebConfigurationProperty -Filter "system.webServer/security/authentication/windowsAuthentication" -Name "enabled" -Value $false -PSPath "IIS:\sites\$siteName"
    Write-Host "Windows Authentication disabled for $siteName."
    
    # 4. Restart the website
    Restart-WebItem -PSPath "IIS:\sites\$siteName"
    Write-Host "Website $siteName restarted."
} else {
    Write-Host "Could not find an IIS site bound to port 8099. Please check IIS site settings manually."
}

# 5. Ensure IIS Application Request Routing (ARR) Proxy is enabled globally
Set-WebConfigurationProperty -PSPath 'MACHINE/WEBROOT/APPHOST' -Filter "system.webServer/proxy" -Name "enabled" -Value $true
Write-Host "ARR Proxy enabled globally."
