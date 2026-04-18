# Luontopeli - Android-sovellus

Luontopeli on Android-pohjainen sovellus. Sovellus kannustaa käyttäjää liikkumaan luonnossa seuraamalla kävelyreittejä ja keräämällä matkan varrelta "luontohavaintoja".

## Mitä sovellus tekee?
* **Reitin seuranta:** Sovellus käyttää GPS-sijaintia ja Google Mapsia näyttääkseen käyttäjän kulkeman reitin kartalla reaaliajassa.
* **Askelmittaus:** Sovellus hyödyntää laitteen omia antureita laskemaan otetut askeleet kävelyn aikana.
* **Tietokanta:** Kävelysessiot tallentuvat paikalliseen tietokantaan, jolloin käyttäjä voi tarkastella historiaansa myöhemmin.
* **Pilvitallennus:** Sovellus synkronoi tietoja Firebase Firestoreen.

## Miten se toimii?
1. **Käynnistys:** Käyttäjä antaa tarvittavat luvat.
2. **Kävely:** Käyttäjä aloittaa "Walk"-osion, jolloin sovellus alkaa piirtää reittiä kartalle ja laskea askeleita.
3. **Tallennus:** Kävelyn päätyttyä tiedot (matka, askeleet, aika) tallennetaan Room-tietokantaan.
4. **Karttanäkymä:** Sovellus hyödyntää Jetpack Composea ja Google Maps SDK:ta käyttöliittymän ja kartan näyttämiseen.

## Tekniset ominaisuudet
* **Kieli:** Kotlin
* **Käyttöliittymä:** Jetpack Compose
* **Arkkitehtuuri:** MVVM (ViewModel, LiveData/StateFlow)
* **Tietokanta:** Room (paikallinen) & Firebase Firestore (pilvi)
* **Dependency Injection:** Hilt
