# CARTAVIA 4GB RAM Local SLM Benchmark Script (TECNO_CLA5)
param(
    [string]$DeviceSerial = "192.168.1.4:41171"
)

$adb = "C:\Users\Ngoc Tan\scoop\shims\adb.exe"
& $adb connect $DeviceSerial

Write-Host "=== 1. Baseline App PSS Memory (Tier 1) ==="
& $adb -s $DeviceSerial shell dumpsys meminfo com.cartavia.app | Select-String -Pattern "TOTAL PSS|TOTAL:"

Write-Host "=== 2. Models directory on device (filesDir/models) ==="
& $adb -s $DeviceSerial shell run-as com.cartavia.app ls -lh files/models 2>$null

Write-Host "=== 3. Streaming CartaviaSlmBench logs (Ctrl+C to stop) ==="
& $adb -s $DeviceSerial logcat -s CartaviaSlmBench:I
