# AddrStreetCopier — плагин для JOSM

Простой плагин: запоминает `name` последней выделенной именованной дороги
и по нажатию **Shift+T** записывает его в атрибут `addr:street` выделенных
объектов с ключом `building`.

## Как пользоваться

1. Установите `dist/AddrStreetCopier.jar` в JOSM (см. ниже).
2. Выделите дорогу (way с тегами `highway` + `name`) — её `name` сохранится в буфер плагина.
3. Выделите объект (или несколько) с тегом `building`.
4. Нажмите **Shift+T** (или пункт **Paste street name into addr:street** в меню **Ещё инструменты**) — у выделенных зданий появится `addr:street = <name дороги>`.

В правом нижнем углу JOSM появляется уведомление о результате
(сколько объектов обновлено / нет буфера / нет здания в выделении).

Особенности поведения:

- В буфер попадает только одиночное выделение way с ключами `highway` и `name`.
  Если выделено несколько объектов сразу — буфер не меняется.
- Если у объекта уже есть `addr:street`, значение перезаписывается.
- Shift+T работает во всём окне JOSM (глобальная горячая клавиша плагина); действие также доступно в меню «Ещё инструменты».

## Установка

Скопируйте jar в папку плагинов JOSM и перезапустите JOSM:

- Linux: `~/.local/share/JOSM/plugins/`
- Windows: `%APPDATA%\JOSM\plugins\`
- macOS: `~/Library/Application Support/JOSM/plugins/`

Либо положите jar в `plugins/` каталога установки JOSM.

## Сборка из исходников

Нужен JDK 11+ и Ant:

```
ant dist
```

build.xml сам скачает josm-snapshot-19729.jar (в `~/.josm-test/`) и соберёт
`dist/AddrStreetCopier.jar`.

## Структура

- `src/org/openstreetmap/josm/plugins/addrstreetcopier/AddrStreetCopierPlugin.java` — весь код плагина
- `build.xml` — сборка
- `dist/AddrStreetCopier.jar` — готовый собранный плагин
