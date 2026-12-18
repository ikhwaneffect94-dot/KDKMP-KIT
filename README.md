# KDKMP KIT — Android

KDKMP KIT is an offline Android workspace for KDKMP templates. It separates documents that users must fill in from manuals and learning materials.

## Main areas
- **Input & Pengelolaan (64 documents):** simple app forms for Excel/Word/PDF templates. Users do not edit a spreadsheet grid or Word page directly.
- **Pustaka KDKMP (16 documents):** manuals, SOP, books, PDFs and training materials rendered inside the app. Scan-based PDF/slide materials use bundled page images.

## Template integrity
The app writes the entered data into a copy of the original source template:
- XLSX: updates mapped input cells and leaves other workbook parts, sheet styles, formulas and formatting in place.
- DOCX: updates mapped table cells in the DOCX package.
- PDF: writes input values over the source page using PDFBox.

The original template in app-private storage is not modified. Export creates a separate file with its original extension and suggested filename. **The Reviu KDKMP Tahap II PDF currently has only the identity-page fields mapped; its checklist, interview, measurement and observation pages (2–11) still need full field/coordinate mapping, so do not treat that PDF export as a complete review form yet.**

## Module classification
The catalogue contains 80 original files: 64 input/work documents and 16 library documents. The groups and module titles follow the source ZIP folders.

## One-time repository asset setup (maintainer)
The GitHub connector used to maintain this repository can commit source-code text but cannot upload local binary archive files. Before distributing a complete APK, upload the prepared `KDKMP-KIT-assets-upload.zip` once to the repository root. The GitHub Actions workflow unpacks it into `app/src/main/assets/`. It contains:
- `source_templates.zip.gz` — the 64 original input templates in their original folder paths.
- `library_assets.zip` — extracted text for all 16 library items plus 304 bundled visual pages for scan-based PDFs and onboarding slides.

After the upload is committed, GitHub Actions validates both assets and automatically builds the APK. End users do not select or import any ZIP file: the APK unpacks its embedded assets on first launch.

## Build
Workflow: **Actions → Build Android APK**. A successful run publishes `KDKMP-KIT-Android-APK` under Artifacts. This is a debug APK intended for internal testing, not a Play Store release.

## Local development
Requirements: JDK 17, Gradle 8.9, Android SDK Platform 35 and Build Tools 35.0.0.

```bash
gradle --no-daemon assembleDebug
```

APK path: `app/build/outputs/apk/debug/app-debug.apk`.
