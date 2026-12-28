param([Parameter(Mandatory=$true)][string]$Destino)
$ErrorActionPreference = 'Stop'
$dir=$PSScriptRoot
$adb=(Get-Command adb.exe -ErrorAction Stop).Source
if((& $adb -s $Destino get-state) -ne 'device'){throw 'Verifica la conexión y autorización del televisor'}
& "$dir\gradlew.bat" -p $dir --max-workers=3 assembleDebug
if($LASTEXITCODE){throw 'Falló la compilación'}
& $adb -s $Destino push "$dir\app\build\outputs\apk\debug\app-debug.apk" /data/local/tmp/figueroa-home.apk
if($LASTEXITCODE){throw 'Falló la transferencia'}
$install=& $adb -s $Destino shell pm install -r --user 0 /data/local/tmp/figueroa-home.apk
$install
if($install -notcontains 'Success'){throw 'No se pudo instalar'}
& $adb -s $Destino shell am start -W -n com.gathin.tvhome/.MainActivity
Start-Sleep 3
$focus=& $adb -s $Destino shell 'dumpsys activity activities | grep mFocusedApp'
if($focus -notmatch 'com.gathin.tvhome'){throw 'Comprueba el inicio en pantalla'}
