param([Parameter(Mandatory=$true)][string]$Destino)
$ErrorActionPreference='Stop'
$adb=(Get-Command adb.exe -ErrorAction Stop).Source
foreach($dato in 'backup/properties.txt','backup/disabled-0.txt','cambios.txt'){
  if(!(Test-Path -LiteralPath (Join-Path $PSScriptRoot $dato))){throw "Falta el archivo privado $dato"}
}
function Invoke-TVCommand([string]$orden){
  $result=& $adb -s $Destino shell $orden
  if($LASTEXITCODE){throw "Error ADB $orden"}
  $result
}
if((Invoke-TVCommand 'getprop ro.product.device') -ne 'alimos' -or (Invoke-TVCommand 'getprop ro.serialno') -ne ((Get-Content "$PSScriptRoot\backup\properties.txt" | Where-Object {$_ -match '^\[ro.serialno\]'}) -replace '^.*: \[(.*)\]$','$1')){throw 'Verifica el televisor'}
$previos=Get-Content "$PSScriptRoot\backup\disabled-0.txt"
foreach($p in (Get-Content "$PSScriptRoot\cambios.txt")){
  if($p -notmatch '^[\w.]+$' -or $previos -contains "package:$p"){continue}
  Invoke-TVCommand "pm enable --user 0 $p"
  if((Invoke-TVCommand 'pm list packages -d --user 0') -contains "package:$p"){throw "No se pudo activar $p"}
}
if(Test-Path "$PSScriptRoot\inicio-modificado"){
  Invoke-TVCommand 'cmd package set-home-activity --user 0 com.google.android.apps.tv.launcherx/.home.HomeActivity'
  Invoke-TVCommand 'input keyevent HOME'
  Start-Sleep 3
  Invoke-TVCommand 'dumpsys activity activities | grep mFocusedApp'
}
