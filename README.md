# SPI ÉRUDITION 1.0.8

Android: JDK 17, Gradle 8.9, SDK 35. Build with `gradle -p android :app:assembleRelease`.
The app uses the single-file `index.html` as a bundled offline asset.
- Non-verbal: handwritten answers and external grading.
- Other chapters: choice questions, automatic grading and external feedback for ungraded questions.
- Data: existing IndexedDB and JSON backups; native Android document picker and answer PNG sharing.
- OCR and camera-based textbook registration removed. Textbook contents can be developed separately and added to the HTML source.
- Signing keys are not part of this repository. Physical device testing is separate.

## Curriculum updates
The separately maintained public `spi-materials` branch contains `catalog.json`. Increment its revision for each change, retaining stable IDs and all previously published entries. The app checks asynchronously after startup and applies at home. See the catalog branch README for its schema and privacy rules. No answers, backup data, signing keys or source textbook images are sent to the repository.

The top screen shows the applied catalog revision as P001, P002, ... independently of the Android app version. A successful catalog save increments the displayed P number; offline use shows the last saved revision.

## Launcher artwork
The approved matte black/red, metallic SPI icon is an independent PNG resource at `android/app/src/main/res/drawable-nodpi/spi_launcher.png` (512×512). Update only this resource for future icon artwork changes and increment the app version; Android launcher changes require an APK update. Curriculum revisions remain independent.
