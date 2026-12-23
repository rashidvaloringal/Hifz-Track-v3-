# Hifz Track V3 — React / TypeScript / Vite / Capacitor migration

This branch is based on `native-offline-integration` and carries forward its full application source and assets.

## Migration approach
- React + TypeScript + Vite provide the new app entry point and build pipeline.
- The complete existing Hifz Track UI markup, CSS, and JavaScript runtime are preserved intact for feature parity.
- The legacy runtime is loaded as a classic script so inline actions and existing global integrations continue to work during migration.
- Existing Mushaf assets, 604 QCF V1 fonts, Quran data, offline audio, persistent storage, lesson, report and marking workflows remain in this branch.
- This is the first full-source migration baseline, not a claim that every legacy function has already been rewritten into independent React components.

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
