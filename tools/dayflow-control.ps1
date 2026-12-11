param([string]$Action='diagnose',[string]$Profile=(Join-Path $env:LOCALAPPDATA 'DAYFLOW\offline'))
$root=Split-Path $PSScriptRoot
$pidFile=Join-Path $Profile 'dayflow.pid'
function Get-Dayflow {
  if(!(Test-Path -LiteralPath $pidFile)){return $null}
  $id=[int](Get-Content -LiteralPath $pidFile -TotalCount 1)
  $p=Get-CimInstance Win32_Process -Filter "ProcessId=$id"
  # A stale pid file may point at an unrelated process; only accept DAYFLOW itself.
  if($p -and ($p.CommandLine -match 'dayflow\.jar' -or $p.Name -eq 'DAYFLOW.exe')){$p}
}
$p=Get-Dayflow
if($Action -eq 'stop'){
  if(!$p){'DAYFLOW is not running.';exit 0}
  Set-Content -LiteralPath (Join-Path $Profile 'command.txt') -Value 'stop' -Encoding ascii
  for($i=0;$i -lt 20 -and (Get-Process -Id $p.ProcessId -ErrorAction SilentlyContinue);$i++){Start-Sleep -Milliseconds 300}
  if(Get-Process -Id $p.ProcessId -ErrorAction SilentlyContinue){Get-CimInstance Win32_Process -Filter "ParentProcessId=$($p.ProcessId)" | Where-Object Name -eq 'DayflowMedia.exe' | ForEach-Object {Stop-Process -Id $_.ProcessId -Force};Stop-Process -Id $p.ProcessId -Force;'DAYFLOW did not answer and was ended.'}else{'DAYFLOW stopped. Your normal wallpaper is back.'}
  exit 0
}
'== DAYFLOW diagnostics =='
$os=Get-CimInstance Win32_OperatingSystem; "Windows      $($os.Caption) build $($os.BuildNumber)"
$java=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin\java.exe'}else{'java'}
$jv=Get-Item -LiteralPath $java -ErrorAction SilentlyContinue; "Java         $(if($jv){$jv.VersionInfo.ProductVersion}else{$java})"
"App jar      $((Test-Path -LiteralPath (Join-Path $root 'build\dayflow.jar')) -or (Test-Path -LiteralPath (Join-Path $root 'app\dayflow.jar')))"
"Media helper $((Test-Path -LiteralPath (Join-Path $root 'native\publish\DayflowMedia.exe')) -or (Test-Path -LiteralPath (Join-Path $root 'app\native\publish\DayflowMedia.exe')))"
"Profile      $Profile"
if(!$p){'DAYFLOW is not running. Start it with start-dayflow.cmd.'}else{
  $g=Get-Process -Id $p.ProcessId; "Process      $($p.Name) pid $($p.ProcessId), $([int]($g.WorkingSet64/1MB)) MB"
  $status=Join-Path $Profile 'status.txt'; Remove-Item -LiteralPath $status -ErrorAction SilentlyContinue
  Set-Content -LiteralPath (Join-Path $Profile 'command.txt') -Value 'status' -Encoding ascii
  for($i=0;$i -lt 12 -and !(Test-Path -LiteralPath $status);$i++){Start-Sleep -Milliseconds 300}
  ''; if(Test-Path -LiteralPath $status){Get-Content -LiteralPath $status}else{'No answer from DAYFLOW. It may be busy or showing a dialog.'}
}
''; '-- last log lines --'; $log=Join-Path $Profile 'dayflow.log'; if(Test-Path -LiteralPath $log){Get-Content -LiteralPath $log -Tail 12}
