#Requires -Version 5.1
<#
.SYNOPSIS
    Prépare ADONIS pour tester le lecteur Proust sur plusieurs formats d'appareils.

.DESCRIPTION
    1. Relève l'environnement (machine, Git, Java, SDK Android, accélération, espace disque).
    2. Clone le dépôt central en lecture (aucune écriture dans le dépôt central)
       et exécute la commande de référence gradlew.bat testDebugUnitTest assembleDebug,
       deux fois, pour mesurer la première compilation et une compilation suivante.
    3. Installe les images système de l'émulateur.
       Aucune licence n'est acceptée à votre place : si sdkmanager pose la question,
       c'est vous qui répondez dans cette fenêtre.
    4. Crée des appareils virtuels (AVD) de formats différents, sans jamais écraser un AVD existant.
    5. Démarre un émulateur, installe l'APK, ouvre l'application et enregistre une capture d'écran.
       L'émulateur reste ouvert pour les essais suivants.

    Tout est consigné dans <Racine>\journaux\ : résumé, transcription, journal Gradle, captures.

.PARAMETER Racine
    Dossier de travail. Par défaut, le dossier parent de celui qui contient ce script.

.PARAMETER Branche
    Branche du dépôt central à compiler et à installer. Par défaut : claude/mvp-base-aout,
    la branche de travail en cours. Si le clone local existe déjà et ne contient aucune
    modification, il est placé sur cette branche et mis à jour en avance rapide
    (git pull --ff-only) ; s'il contient des modifications, il est laissé tel quel.

.PARAMETER Avec16Ko
    Installe aussi l'image Android 16 à pages mémoire de 16 Ko (environ 1,7 Gio de plus)
    et crée l'AVD correspondant.

.PARAMETER SansEmulateur
    Ne démarre pas d'émulateur à la fin (ni, par conséquent, les tests instrumentés).

.PARAMETER SansTestsInstrumentes
    Ne lance pas les tests instrumentés (gradlew connectedDebugAndroidTest) sur l'émulateur.
    Par défaut, ils sont lancés et leurs résultats et captures sont copiés dans
    <Racine>\journaux\tests-<horodatage>\.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File "D:\@REFERENCES\_Technique\ProustReader\outils\Preparer-Emulateurs.ps1"

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File "D:\@REFERENCES\_Technique\ProustReader\outils\Preparer-Emulateurs.ps1" -Branche main
#>
param(
    [string]$Racine = (Split-Path -Parent $PSScriptRoot),
    [string]$DepotCentral = 'D:\@REFERENCES\_Technique\_git\proust-reader.git',
    [string]$Branche = 'claude/mvp-base-aout',
    [switch]$Avec16Ko,
    [switch]$SansEmulateur,
    [switch]$SansTestsInstrumentes
)

$ErrorActionPreference = 'Stop'
$horodatage = Get-Date -Format 'yyyyMMdd-HHmmss'
$journaux = Join-Path $Racine 'journaux'
New-Item -ItemType Directory -Force -Path $journaux | Out-Null
$resume = Join-Path $journaux "resume-$horodatage.txt"
Start-Transcript -Path (Join-Path $journaux "transcription-$horodatage.txt") | Out-Null

function Note([string]$texte) {
    $ligne = '[{0}] {1}' -f (Get-Date -Format 'HH:mm:ss'), $texte
    Write-Host $ligne
    Add-Content -Path $resume -Value $ligne -Encoding UTF8
}

# Exécute une commande par cmd.exe et renvoie sa sortie (stdout et stderr) ; le code de sortie reste dans $LASTEXITCODE.
function Sortie([string]$commande) {
    # /s et la paire de guillemets englobante : cmd.exe retire exactement ces guillemets extérieurs
    # et conserve ceux des chemins et des arguments.
    $texte = (cmd.exe /d /s /c ('"' + $commande + ' 2>&1"')) -join [Environment]::NewLine
    return $texte
}

# Lance un exécutable sans passer par cmd.exe (chemins avec espaces, comme C:\Program Files) et
# renvoie sa sortie standard et d'erreur réunies.
function Executer([string]$exe, [string]$arguments) {
    $info = New-Object System.Diagnostics.ProcessStartInfo
    $info.FileName = $exe
    $info.Arguments = $arguments
    $info.UseShellExecute = $false
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    $info.CreateNoWindow = $true
    $processus = [System.Diagnostics.Process]::Start($info)
    $erreur = $processus.StandardError.ReadToEndAsync()
    $sortieStandard = $processus.StandardOutput.ReadToEnd()
    $processus.WaitForExit()
    return ($sortieStandard + $erreur.Result).Trim()
}

function Verifier([int]$code, [string]$etape) {
    if ($code -ne 0) { throw "$etape a échoué (code de sortie $code). Voir $journaux." }
}

function Definir-Valeur([string]$fichier, [string]$cle, [string]$valeur) {
    $lignes = @(Get-Content -Path $fichier -Encoding UTF8)
    $motif = '^' + [regex]::Escape($cle) + '\s*='
    $trouve = $false
    $resultat = foreach ($l in $lignes) {
        if ($l -match $motif) { $trouve = $true; "$cle=$valeur" } else { $l }
    }
    if (-not $trouve) { $resultat = @($resultat) + "$cle=$valeur" }
    # config.ini est lu par l'émulateur : UTF-8 sans BOM (les valeurs écrites sont en ASCII).
    [System.IO.File]::WriteAllLines($fichier, [string[]]$resultat, (New-Object System.Text.UTF8Encoding($false)))
}

try {
    # ------------------------------------------------------------------
    # 1. Environnement
    # ------------------------------------------------------------------
    Note "=== 1. Environnement ==="
    Note "Machine : $env:COMPUTERNAME ; utilisateur : $env:USERNAME"
    Note "PowerShell : $($PSVersionTable.PSVersion)"
    Note "Dossier de travail : $Racine"
    Note ("Git : " + (Sortie 'git --version'))
    Note ("JAVA_HOME initial : " + $env:JAVA_HOME)

    # Gradle exige un JDK 17 ou plus récent. On reprend JAVA_HOME s'il est valide, sinon le JDK
    # fourni avec Android Studio (jbr) ou un JDK installé aux emplacements usuels. Le choix ne
    # vaut que pour cette fenêtre : aucune variable d'environnement permanente n'est modifiée.
    $candidatsJdk = @()
    if ($env:JAVA_HOME) { $candidatsJdk += $env:JAVA_HOME }
    $javaSurPath = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($javaSurPath) { $candidatsJdk += (Split-Path -Parent (Split-Path -Parent $javaSurPath.Source)) }
    foreach ($motif in @(
        (Join-Path $env:ProgramFiles 'Android\Android Studio*\jbr'),
        (Join-Path $env:LOCALAPPDATA 'Programs\Android Studio*\jbr'),
        (Join-Path $env:LOCALAPPDATA 'JetBrains\Toolbox\apps\AndroidStudio\*\*\jbr'),
        (Join-Path $env:ProgramFiles 'Eclipse Adoptium\jdk-*'),
        (Join-Path $env:ProgramFiles 'Microsoft\jdk-*'),
        (Join-Path $env:ProgramFiles 'Java\jdk-*'),
        (Join-Path $env:ProgramFiles 'Zulu\zulu-*')
    )) {
        $candidatsJdk += @(Get-Item -Path $motif -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { $_.FullName })
    }
    $jdk = $null
    foreach ($candidat in $candidatsJdk) {
        $javaExe = Join-Path $candidat 'bin\java.exe'
        if (-not (Test-Path $javaExe)) { continue }
        $version = (Executer $javaExe '-version') -split "`r?`n" | Select-Object -First 1
        if ($version -match 'version "(\d+)') {
            $majeure = [int]$Matches[1]
            Note "JDK trouvé : $candidat ($version)"
            if ($majeure -ge 17) { $jdk = $candidat; break }
        }
    }
    if (-not $jdk) {
        throw ("Aucun JDK 17 ou plus récent n'a été trouvé (JAVA_HOME vide, java absent du PATH, ni Android Studio ni JDK " +
            "aux emplacements usuels). Installez par exemple Eclipse Temurin 21 avec la commande " +
            "« winget install EclipseAdoptium.Temurin.21.JDK », fermez cette fenêtre, ouvrez-en une nouvelle et relancez le script.")
    }
    $env:JAVA_HOME = $jdk
    $env:Path = (Join-Path $jdk 'bin') + ';' + $env:Path
    Note "JDK utilisé pour la compilation : $jdk"

    $sdk = $env:ANDROID_HOME
    if (-not $sdk) { $sdk = $env:ANDROID_SDK_ROOT }
    if (-not $sdk) { $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
    $sdkmanager = Join-Path $sdk 'cmdline-tools\latest\bin\sdkmanager.bat'
    $avdmanager = Join-Path $sdk 'cmdline-tools\latest\bin\avdmanager.bat'
    $emulateur = Join-Path $sdk 'emulator\emulator.exe'
    $adb = Join-Path $sdk 'platform-tools\adb.exe'
    Note "SDK Android : $sdk"
    # Gradle lit l'emplacement du SDK dans ANDROID_HOME (le clone n'a pas de local.properties,
    # fichier propre à chaque poste et exclu du dépôt). Valable pour cette fenêtre seulement.
    $env:ANDROID_HOME = $sdk
    foreach ($outil in @($sdkmanager, $avdmanager, $emulateur, $adb)) {
        if (-not (Test-Path $outil)) { throw "Outil introuvable : $outil. Installez « Android SDK Command-line Tools (latest) », « Android Emulator » et « Platform-Tools » depuis le SDK Manager d'Android Studio, puis relancez." }
    }
    Sortie "`"$sdkmanager`" --list_installed" | Set-Content -Path (Join-Path $journaux "sdk-installe-$horodatage.txt") -Encoding UTF8
    Note "Paquets SDK installés : voir sdk-installe-$horodatage.txt"
    Note ("Version de l'émulateur : " + ((Sortie "`"$emulateur`" -version") -split [Environment]::NewLine | Select-Object -First 1))

    $accel = Sortie "`"$emulateur`" -accel-check"
    Note "Accélération matérielle (emulator -accel-check) :"
    $accel -split [Environment]::NewLine | ForEach-Object { Note "    $_" }
    $accelOk = ($LASTEXITCODE -eq 0)

    $avdHome = $env:ANDROID_AVD_HOME
    if (-not $avdHome) { $avdHome = Join-Path $env:USERPROFILE '.android\avd' }
    foreach ($chemin in @($sdk, $avdHome, $Racine)) {
        $lecteur = (Split-Path -Qualifier $chemin).TrimEnd(':')
        $libre = [math]::Round((Get-PSDrive -Name $lecteur).Free / 1GB, 1)
        Note "Espace libre sur ${lecteur}: : $libre Gio (pour $chemin)"
    }
    $lecteurSdk = (Split-Path -Qualifier $sdk).TrimEnd(':')
    $libreSdk = (Get-PSDrive -Name $lecteurSdk).Free / 1GB
    $besoin = if ($Avec16Ko) { 20 } else { 15 }
    if ($libreSdk -lt $besoin) { throw ("Espace insuffisant sur ${lecteurSdk}: ({0:N1} Gio libres, {1} Gio demandés pour les images et les AVD)." -f $libreSdk, $besoin) }

    # ------------------------------------------------------------------
    # 2. Clone et compilation de référence sous Windows
    # ------------------------------------------------------------------
    Note "=== 2. Clone et compilation de référence ==="
    $depot = Join-Path $Racine 'depot'
    if (-not (Test-Path (Join-Path $depot '.git'))) {
        Note "git clone --branch $Branche $DepotCentral -> $depot"
        Sortie "git -c `"safe.directory=$DepotCentral`" clone --branch `"$Branche`" `"$DepotCentral`" `"$depot`"" | Out-Null
        Verifier $LASTEXITCODE 'git clone'
    }
    Push-Location $depot
    try {
        $modifications = Sortie 'git status --porcelain'
        if ($modifications.Trim()) {
            Note "Clone existant avec des modifications locales : laissé tel quel, sans changement de branche."
        } else {
            Note "Mise à jour du clone sur la branche $Branche (avance rapide uniquement)."
            Sortie "git -c `"safe.directory=$DepotCentral`" fetch origin" | Out-Null
            Verifier $LASTEXITCODE 'git fetch'
            Sortie "git checkout `"$Branche`"" | Out-Null
            Verifier $LASTEXITCODE "git checkout $Branche"
            Sortie "git -c `"safe.directory=$DepotCentral`" pull --ff-only" | Out-Null
            Verifier $LASTEXITCODE 'git pull --ff-only'
        }
        Note ("git status : " + (Sortie 'git status --short --branch'))
        Note ("git remote : " + ((Sortie 'git remote -v') -replace [Environment]::NewLine, ' | '))
        Note ("git log : " + ((Sortie 'git log -5 --oneline --decorate') -replace [Environment]::NewLine, ' | '))
        $versionGradle = Sortie 'gradlew.bat --version'
        $versionGradle | Set-Content -Path (Join-Path $journaux "gradle-version-$horodatage.txt") -Encoding UTF8
        ($versionGradle -split [Environment]::NewLine) | Where-Object { $_ -match '^(Gradle|Kotlin|Launcher JVM|Daemon JVM|OS)' } | ForEach-Object { Note "    $_" }

        foreach ($passage in @('premiere', 'seconde')) {
            $journalGradle = Join-Path $journaux "gradle-$passage-$horodatage.txt"
            $duree = Measure-Command {
                cmd.exe /d /s /c ('"gradlew.bat --no-daemon --console=plain --warning-mode all testDebugUnitTest assembleDebug > "' + $journalGradle + '" 2>&1"')
            }
            $code = $LASTEXITCODE
            Note ("Compilation {0} : code {1}, {2:N0} s (journal : {3})" -f $passage, $code, $duree.TotalSeconds, (Split-Path -Leaf $journalGradle))
            Verifier $code "La compilation $passage"
        }
        $avertissements = @(Select-String -Path (Join-Path $journaux "gradle-premiere-$horodatage.txt") -Pattern '^w: |warning:' )
        Note "Avertissements de compilation (lignes « w: » ou « warning: ») : $($avertissements.Count)"
        foreach ($xml in Get-ChildItem -Path 'app\build\test-results\testDebugUnitTest' -Filter '*.xml') {
            [xml]$r = Get-Content -Path $xml.FullName -Encoding UTF8
            $s = $r.testsuite
            Note "Tests $($s.name) : $($s.tests) tests, $($s.failures) échecs, $($s.errors) erreurs, $($s.skipped) ignorés"
        }
        $apk = Join-Path $depot 'app\build\outputs\apk\debug\app-debug.apk'
        Note ("APK debug : {0:N0} octets ({1})" -f (Get-Item $apk).Length, $apk)
    } finally {
        Pop-Location
    }

    # ------------------------------------------------------------------
    # 3. Images système (aucune licence acceptée automatiquement)
    # ------------------------------------------------------------------
    Note "=== 3. Images système ==="
    $images = @(
        'system-images;android-36;google_apis;x86_64',
        'system-images;android-26;google_apis;x86_64'
    )
    if ($Avec16Ko) { $images += 'system-images;android-36;google_apis_ps16k;x86_64' }
    # sdkmanager est désormais un relais vers la nouvelle « Android CLI », qui attend des chemins
    # de paquets séparés par des barres obliques (system-images/android-36/...) : avec des
    # points-virgules, chaque segment est lu comme un paquet distinct.
    $paquets = @($images | ForEach-Object { $_ -replace ';', '/' })
    Note ("Installation : " + ($paquets -join ', '))
    Note "Si une licence est présentée, lisez-la et répondez vous-même dans cette fenêtre."
    & $sdkmanager @paquets
    Verifier $LASTEXITCODE 'sdkmanager (images système)'
    # Le relais peut renvoyer 0 même quand un paquet est introuvable : on vérifie sur le disque.
    foreach ($image in $images) {
        $dossierImage = Join-Path $sdk ($image -replace ';', '\')
        if (-not (Test-Path (Join-Path $dossierImage 'source.properties'))) {
            throw "Image système absente après installation : $dossierImage. Installez « $($image -replace ';', '/') » depuis le SDK Manager d'Android Studio (onglet SDK Platforms, case « Show Package Details »), puis relancez le script."
        }
        Note "Image système présente : $dossierImage"
    }

    # ------------------------------------------------------------------
    # 4. Appareils virtuels
    # ------------------------------------------------------------------
    Note "=== 4. Appareils virtuels ==="
    # Les dimensions et densités des profils « S23U » sont des HYPOTHÈSES à confirmer sur le
    # Galaxy S23 Ultra réel (adb shell wm size ; adb shell wm density).
    $profils = @(
        @{ Nom = 'PR_S23U_FHD_API36';   Image = 'system-images;android-36;google_apis;x86_64'; L = 1080; H = 2316; D = 450; Ram = 4096; Desc = 'Grand téléphone, résolution par défaut (hypothèse S23 Ultra FHD+)' },
        @{ Nom = 'PR_S23U_QHD_API36';   Image = 'system-images;android-36;google_apis;x86_64'; L = 1440; H = 3088; D = 600; Ram = 4096; Desc = 'Grand téléphone très dense (hypothèse S23 Ultra WQHD+)' },
        @{ Nom = 'PR_Moyen_API36';      Image = 'system-images;android-36;google_apis;x86_64'; L = 1080; H = 2400; D = 420; Ram = 3072; Desc = 'Téléphone milieu de gamme' },
        @{ Nom = 'PR_Petit_API26';      Image = 'system-images;android-26;google_apis;x86_64'; L = 720;  H = 1520; D = 320; Ram = 2048; Desc = 'Petit téléphone peu dense, Android 8 (minimum de l application)' },
        @{ Nom = 'PR_Tablette_API36';   Image = 'system-images;android-36;google_apis;x86_64'; L = 1600; H = 2560; D = 320; Ram = 4096; Desc = 'Tablette 10 pouces' }
    )
    if ($Avec16Ko) {
        $profils += @{ Nom = 'PR_16Ko_API36'; Image = 'system-images;android-36;google_apis_ps16k;x86_64'; L = 1080; H = 2400; D = 420; Ram = 4096; Desc = 'Téléphone, pages mémoire de 16 Ko' }
    }
    $existants = (Sortie "`"$avdmanager`" list avd -c") -split [Environment]::NewLine
    foreach ($p in $profils) {
        if ($existants -contains $p.Nom) {
            Note "AVD déjà présent, laissé intact : $($p.Nom)"
            continue
        }
        Note "Création de l'AVD $($p.Nom) : $($p.Desc) ; $($p.L) x $($p.H) px, $($p.D) dpi"
        $sortieCreation = Sortie "echo no| `"$avdmanager`" create avd -n $($p.Nom) -k `"$($p.Image)`""
        $codeCreation = $LASTEXITCODE
        if ($codeCreation -ne 0) { Note "Sortie d'avdmanager : $sortieCreation" }
        Verifier $codeCreation "avdmanager create avd $($p.Nom)"
        $config = Join-Path $avdHome "$($p.Nom).avd\config.ini"
        if (-not (Test-Path $config)) { throw "config.ini introuvable pour $($p.Nom) : $config. Sortie : $sortieCreation" }
        Definir-Valeur $config 'hw.lcd.width' $p.L
        Definir-Valeur $config 'hw.lcd.height' $p.H
        Definir-Valeur $config 'hw.lcd.density' $p.D
        Definir-Valeur $config 'skin.name' ("{0}x{1}" -f $p.L, $p.H)
        Definir-Valeur $config 'skin.path' '_no_skin'
        Definir-Valeur $config 'skin.dynamic' 'yes'
        Definir-Valeur $config 'showDeviceFrame' 'no'
        Definir-Valeur $config 'hw.ramSize' $p.Ram
        Definir-Valeur $config 'hw.keyboard' 'yes'
        Definir-Valeur $config 'hw.gpu.enabled' 'yes'
        Definir-Valeur $config 'hw.gpu.mode' 'auto'
        Definir-Valeur $config 'hw.initialOrientation' 'portrait'
        Definir-Valeur $config 'disk.dataPartition.size' '6G'
        Definir-Valeur $config 'avd.ini.displayname' $p.Nom
    }
    Note ("AVD disponibles : " + ((Sortie "`"$avdmanager`" list avd -c") -replace [Environment]::NewLine, ', '))

    # ------------------------------------------------------------------
    # 5. Premier essai sur émulateur
    # ------------------------------------------------------------------
    if ($SansEmulateur) {
        Note "Démarrage de l'émulateur ignoré (-SansEmulateur)."
    } elseif (-not $accelOk) {
        Note "Accélération matérielle indisponible : émulateur non démarré. Voir le détail de -accel-check ci-dessus."
    } else {
        Note "=== 5. Premier essai sur émulateur ==="
        $nom = 'PR_S23U_FHD_API36'
        Start-Process -FilePath $emulateur -ArgumentList @('-avd', $nom, '-no-snapshot-load', '-no-boot-anim') | Out-Null
        Note "Émulateur $nom lancé ; attente du démarrage (5 min au plus)."
        Sortie "`"$adb`" wait-for-device" | Out-Null
        $limite = (Get-Date).AddMinutes(5)
        do {
            Start-Sleep -Seconds 5
            $demarre = (Sortie "`"$adb`" shell getprop sys.boot_completed").Trim()
        } while ($demarre -ne '1' -and (Get-Date) -lt $limite)
        if ($demarre -ne '1') { throw "L'émulateur $nom n'a pas fini de démarrer en 5 minutes." }
        Note ("Android : API " + (Sortie "`"$adb`" shell getprop ro.build.version.sdk").Trim())
        Note ("Écran : " + (Sortie "`"$adb`" shell wm size").Trim() + " ; " + (Sortie "`"$adb`" shell wm density").Trim())
        Note ("Installation de l'APK : " + (Sortie "`"$adb`" install -r `"$apk`"").Trim())
        Sortie "`"$adb`" logcat -c" | Out-Null
        $debut = Get-Date
        Sortie "`"$adb`" shell monkey -p fr.samp.proustreader -c android.intent.category.LAUNCHER 1" | Out-Null
        Start-Sleep -Seconds 15
        Note ("Délai avant capture : {0:N0} s" -f ((Get-Date) - $debut).TotalSeconds)
        $capture = Join-Path $journaux "capture-$nom-$horodatage.png"
        Sortie "`"$adb`" shell screencap -p /sdcard/proust-capture.png" | Out-Null
        Sortie "`"$adb`" pull /sdcard/proust-capture.png `"$capture`"" | Out-Null
        Sortie "`"$adb`" shell rm /sdcard/proust-capture.png" | Out-Null
        Note "Capture : $capture"
        Sortie "`"$adb`" logcat -d -b crash" | Set-Content -Path (Join-Path $journaux "plantages-$nom-$horodatage.txt") -Encoding UTF8
        Note "Journal des plantages : plantages-$nom-$horodatage.txt"

        if (-not $SansTestsInstrumentes) {
            Note "=== 6. Tests instrumentés et captures de contrôle ==="
            Push-Location $depot
            try {
                $journalTests = Join-Path $journaux "gradle-tests-instrumentes-$horodatage.txt"
                $dureeTests = Measure-Command {
                    cmd.exe /d /s /c ('"gradlew.bat --no-daemon --console=plain connectedDebugAndroidTest > "' + $journalTests + '" 2>&1"')
                }
                $codeTests = $LASTEXITCODE
                Note ("Tests instrumentés : code {0}, {1:N0} s (journal : {2})" -f $codeTests, $dureeTests.TotalSeconds, (Split-Path -Leaf $journalTests))
                $dossierTests = Join-Path $journaux "tests-$horodatage"
                New-Item -ItemType Directory -Force -Path $dossierTests | Out-Null
                $resultats = 'app\build\outputs\androidTest-results\connected'
                if (Test-Path $resultats) {
                    foreach ($xml in Get-ChildItem -Path $resultats -Recurse -Filter '*.xml') {
                        Copy-Item -Path $xml.FullName -Destination $dossierTests -Force
                        [xml]$r = Get-Content -Path $xml.FullName -Encoding UTF8
                        $suite = $r.testsuite
                        if ($suite) {
                            Note "Tests $($suite.name) : $($suite.tests) tests, $($suite.failures) échecs, $($suite.errors) erreurs, $($suite.skipped) ignorés"
                            foreach ($cas in @($suite.testcase)) {
                                if ($cas.failure) { Note "    ÉCHEC $($cas.classname).$($cas.name)" }
                            }
                        }
                    }
                } else {
                    Note "Aucun résultat de test instrumenté trouvé ($resultats)."
                }
                $sorties = 'app\build\outputs\connected_android_test_additional_output'
                $captures = @()
                if (Test-Path $sorties) {
                    $captures = @(Get-ChildItem -Path $sorties -Recurse -Filter '*.png')
                    foreach ($image in $captures) { Copy-Item -Path $image.FullName -Destination $dossierTests -Force }
                }
                Note "Captures de contrôle : $($captures.Count) fichier(s) dans $dossierTests"
            } finally {
                Pop-Location
            }
        }
        Note "L'émulateur reste ouvert pour la suite des essais."
    }
    Note "=== TERMINÉ ==="
} catch {
    Note ("ÉCHEC : " + $_.Exception.Message)
    throw
} finally {
    Stop-Transcript | Out-Null
}
