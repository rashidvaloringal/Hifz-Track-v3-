# Hifz Track V3 — React / TypeScript / Vite / Capacitor migration

This branch is based on `native-offline-integration` and carries forward its full application source and assets.

## Migration approach
- React + TypeScript + Vite provide the new app entry point and build pipeline.
- The complete existing Hifz Track UI markup, CSS, and JavaScript runtime are preserved intact for feature parity.
- The legacy runtime is loaded as a classic script so inline actions and existing global integrations continue to work during migration.
- The build copies all existing Quran data, QCF V1 fonts, Mushaf assets, audio/database assets, manifests and offline resources into the Capacitor `dist` bundle.
- Existing native Android plugin setup remains in the Android build workflow.
- Screen-by-screen React conversion is incremental; this baseline prioritizes preserving every existing feature over a risky all-at-once rewrite.

## Commands
```bash
npm install
npm run dev
npm run build
npm run android:add
npm run android:sync
```

## Device validation
A successful build does not prove runtime behavior. Test Mushaf page dimensions, all 604 fonts, lesson start/end, student data, progress reports, marking, audio, backups, restore, fullscreen, and airplane-mode behavior on a physical Android device.
