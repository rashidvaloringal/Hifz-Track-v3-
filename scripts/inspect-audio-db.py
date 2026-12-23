import sqlite3
from pathlib import Path

path = Path('www/mishari_alafasy_sura.db')
if not path.is_file():
    raise SystemExit(f'Missing database: {path}')
con = sqlite3.connect(f'file:{path}?mode=ro', uri=True)
print('DB_FILE:', path, 'BYTES:', path.stat().st_size)
for row in con.execute("SELECT type, name, sql FROM sqlite_master WHERE type IN ('table','index') ORDER BY type, name"):
    print('SCHEMA:', row)
for table, in con.execute("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name"):
    print('TABLE_COUNT:', table, con.execute(f'SELECT COUNT(*) FROM "{table}"').fetchone()[0])
cols = [r[1] for r in con.execute('PRAGMA table_info(timings)')]
print('TIMINGS_COLUMNS:', cols)
if {'sura','ayah','time'}.issubset(cols):
    print('TIMINGS_RANGE:', con.execute('SELECT MIN(sura), MAX(sura), MIN(time), MAX(time) FROM timings').fetchone())
    print('TIMINGS_DISTINCT_SURAHS:', con.execute('SELECT COUNT(DISTINCT sura) FROM timings').fetchone()[0])
    print('TIMINGS_DUPLICATE_KEYS:', con.execute('SELECT COUNT(*) FROM (SELECT sura, ayah FROM timings GROUP BY sura, ayah HAVING COUNT(*) > 1)').fetchone()[0])
    print('TIMINGS_SAMPLE:', con.execute('SELECT sura, ayah, time FROM timings ORDER BY sura, ayah LIMIT 12').fetchall())
    print('TIMINGS_LAST_SAMPLE:', con.execute('SELECT sura, ayah, time FROM timings ORDER BY sura DESC, ayah DESC LIMIT 12').fetchall())
    print('SURAH_COUNTS:')
    for row in con.execute('SELECT sura, COUNT(*), MIN(ayah), MAX(ayah), MIN(time), MAX(time) FROM timings GROUP BY sura ORDER BY sura'):
        print(row)
con.close()
