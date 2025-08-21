# FitBlue

Projeto Android (AGP 8.5.2 / Gradle 8.7 / Kotlin 1.9.24) pronto para abrir no Android Studio.

- **Namespace**: `com.automatizaay.fitblue`
- **compileSdk/targetSdk**: 34
- **Tema**: `Theme.Material3.DayNight.NoActionBar` (Material Components)
- **Permissões BLE**: `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` (Android 12+) e `ACCESS_FINE_LOCATION` (<= Android 11)

## Rodar
1. Abra a pasta `FitBlue` no Android Studio.
2. Confirme o *Gradle Wrapper* e sincronize; o Studio baixará dependências automaticamente.
3. Rode no dispositivo físico (BLE real recomendado).

## Notas
- Manifest usado é o que você forneceu, mantendo tema e permissões.
- `values.zip`, `font.zip` e `fitblue.zip` foram importados. Em caso de conflito de nomes em `res/values`, os arquivos extras foram prefixados com `user_`.
- `MainActivity` inclui solicitação de permissões em tempo de execução e um *scan* BLE simples para validar ambiente.

## Estrutura
```
FitBlue/
  app/
    src/
      main/
        AndroidManifest.xml
        java/com/automatizaay/fitblue/MainActivity.kt
        res/
          layout/activity_main.xml
          values/strings.xml, colors.xml, themes.xml, user_*.xml (se houver)
          font/ (arquivos de font.zip)
          drawable/ic_launcher_foreground.xml
          mipmap-anydpi-v26/ic_launcher*.xml
```
