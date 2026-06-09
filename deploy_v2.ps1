Start-Transcript -Path "d:\Vetest\Backend\backend\deploy_v2_log.txt" -Force

Write-Host "Stopping service Stock_API..."
Stop-Service -Name Stock_API -Force
Start-Sleep -Seconds 3

Write-Host "Ensuring Java processes are terminated..."
$processes = Get-CimInstance Win32_Process -Filter "Name = 'java.exe'"
foreach ($p in $processes) {
    if ($p.CommandLine -like "*shock-management-system*") {
        Write-Host "Killing process $($p.ProcessId) : $($p.CommandLine)"
        Stop-Process -Id $p.ProcessId -Force
    }
}
Start-Sleep -Seconds 2

Write-Host "Attempting to delete production JAR..."
try {
    Remove-Item -Path "C:\inetpub\wwwroot\Vetest_API\shock-management-system.jar" -Force -ErrorAction Stop
    Write-Host "Deleted successfully."
} catch {
    Write-Host "Failed to delete JAR: $_"
}

Write-Host "Copying new JAR to production directory..."
try {
    Copy-Item -Path "d:\Vetest\Backend\backend\target\stock-management-system-0.0.1-SNAPSHOT.jar" -Destination "C:\inetpub\wwwroot\Vetest_API\shock-management-system.jar" -Force -ErrorAction Stop
    Write-Host "Copied successfully."
} catch {
    Write-Host "Failed to copy JAR: $_"
}

Write-Host "Starting service Stock_API..."
Start-Service -Name Stock_API

Write-Host "Checking service status..."
Get-Service -Name Stock_API

Stop-Transcript
