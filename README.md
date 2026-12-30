# Mahjong

Mahjong-pasianssi Androidille, kirjoitettu Javalla. Ei ulkoisia kirjastoja. Android 8.0 tai uudempi.

- `app/` on sovellus. Pelin säännöt ovat luokissa `Game`, `Layout` ja `Tiles`, laattojen piirto luokassa `TileArt` ja väriteemat luokassa `Theme`.
- `esikatselu/` kääntää samat Java-lähteet selaimessa toimivaksi puhelinnäkymäksi.

## Komennot

    gradlew assembleDebug             APK: app/build/outputs/apk/debug/app-debug.apk
    gradlew testDebugUnitTest         testit ja kuvat kansioon app/build/screens
    gradlew :esikatselu:esikatselu    esikatselu: esikatselu/build/Mahjong-esikatselu.html

## Uuden version julkaisu

Kasvata `versionCode` ja `versionName` tiedostossa `app/build.gradle`. Kun muutos tulee päähaaraan, `.github/workflows/julkaisu.yml` ajaa testit, kääntää APK:n ja tekee julkaisun, jonka tagi on versio, esim. `v1.1`.

Allekirjoitusavain on GitHubin salaisuudessa `MAHJONG_AVAIN` base64-muodossa. Avainta ei saa lisätä projektiin. Jos käännät julkaistavan APK:n omalla koneella, kopioi avain tiedostoksi `app/debug.keystore`. Eri avaimella tehty APK ei asennu vanhan version päälle.

Sovellus hakee uusimman julkaisun projektista, joka on tiedostossa `app/src/main/res/values/update.xml`.
Projektin pitää olla julkinen.
