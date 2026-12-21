# Ctools

**App Android gratuita per comandare la Fire TV dal telefono, tramite il Wi-Fi di casa.**
Niente pubblicità, niente account, niente server.

[English version below](#english)

## Cosa fa

- **Telecomando** con rotella, volume, mouse e scrittura del testo; **gamepad**; **specchio dello schermo**.
- **App:** apri, chiudi, disattiva, riattiva, disinstalla, gestisci i permessi, scarica l'APK. Preferite in alto e filtro "Più pesanti".
- **Installa APK** dal telefono, anche più file insieme.
- **Copia di riserva** degli APK delle tue app sul telefono (senza i dati delle app).
- **Gestore file:** copia, sposta, apri sulla TV, manda e scarica file.
- **Screenshot** e **registrazione dello schermo**.
- **Timer sonno**, standby automatico, accensione, salvaschermo, scritte più grandi.
- **Apri un link** sulla TV, incolla testo, canali.
- **Libera memoria**, cancella cache, prova del Wi-Fi, informazioni sul dispositivo.
- **Shell** con comandi salvati.
- Più dispositivi, ricollegamento automatico, 6 combinazioni di colori.

L'app è in italiano.

## Cosa serve

- Un telefono con **Android 7 o più nuovo**.
- Una **Fire TV** con il Debug ADB attivo. L'app è nata e usata su una Fire TV Cube di 3ª generazione. Su altri dispositivi con ADB di rete (porta 5555) può funzionare, ma non è garantito.
- Telefono e TV sulla **stessa rete Wi-Fi**.

## Come si usa

1. Sulla Fire TV apri Impostazioni › La mia Fire TV › Opzioni sviluppatore e attiva **Debug ADB**. I nomi possono cambiare da un modello all'altro.
2. Apri Ctools sul telefono e tocca **Collega**.
3. Sulla TV compare una richiesta di permesso: scegli di consentire sempre.

## Sicurezza

- Il Debug ADB dà il controllo del dispositivo a chi autorizzi. Usalo solo sulla rete di casa e accetta solo i dispositivi che conosci. Se non usi Ctools, spegnilo.
- Ctools si collega solo ai dispositivi della tua rete. Per trovarli prova la porta 5555 sugli indirizzi del Wi-Fi.
- La chiave ADB viene creata sul telefono e resta nella memoria privata dell'app.
- Disattivare app di sistema o usare la Shell può creare problemi alla Fire TV: fallo solo se sai cosa stai toccando.

## Costruire l'app

```
./gradlew assembleDebug
```

Servono JDK 17 e l'SDK Android 34. La chiave di firma ufficiale non è nel progetto.

## Licenza

[GPL-3.0-or-later](LICENSE). Icone: [Tabler Icons](NOTICE.md) (MIT).

Creata da Daigo010, con l'aiuto di Claude (AI di Anthropic).
Progetto indipendente, non collegato ad Amazon. Fire TV è un marchio di Amazon.

---

## English

**Free Android app to control a Fire TV from your phone over your home Wi-Fi.**
No ads, no account, no server. The interface is in Italian.

**Features:** remote control with mouse and text input, gamepad, screen mirroring, app manager (open, stop, disable, uninstall, permissions, APK download), multi-APK install, APK backup, file manager, screenshots and screen recording, sleep timer, auto-standby, open links on the TV, Wi-Fi speed test between phone and TV, device info, shell with saved commands, multiple devices, automatic reconnection, 6 colour themes.

**Requirements:** Android 7+ phone and a Fire TV with ADB debugging enabled, on the same Wi-Fi. Developed and used on a Fire TV Cube (3rd gen); other devices with network ADB (port 5555) may work but are not guaranteed.

**How it works:** the ADB protocol is implemented from scratch in plain Java, with no external libraries. The ADB key is generated on the phone and stays in the app's private storage.

**Security:** ADB gives full control to every device you authorise. Use it only on a network you trust, and turn it off when you don't need it.

**Build:** `./gradlew assembleDebug` (JDK 17, Android SDK 34). The official signing key is not in this repository.

**Licence:** [GPL-3.0-or-later](LICENSE). Icons: [Tabler Icons](NOTICE.md) (MIT).

Made by Daigo010 with the help of Claude (Anthropic's AI). Independent project, not affiliated with Amazon. Fire TV is a trademark of Amazon.
