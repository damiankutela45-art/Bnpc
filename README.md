# Bnpc — testowy plugin dla Paper 1.21.11

Wymaga Citizens zainstalowanego na serwerze. Bnpc tworzy postacie graczy przez Citizens.

## Budowanie

Zainstaluj JDK 21 i Gradle 8.14 lub nowszy, otwórz terminal w tym folderze i uruchom:

```powershell
gradle build
```

Gotowy plik będzie w `build/libs/Bnpc-0.1.0.jar`. Skopiuj go do `plugins` obok Citizens i uruchom serwer.

## Komendy (OP)

- `/bnpc 1` — tworzy NPC w miejscu gracza.
- `/bnpc 1 skin Notch` — ustawia skórkę po nicku.
- `/bnpc 1 name Kowal` — ustawia nazwę.
- `/bnpc 1 text Cześć!` — ustawia pojedynczą kwestię startową.
- `/bnpc 1 odp a Co mam zrobić?` — dodaje odpowiedź `a` do startowego dialogu.
- `/bnpc 1 delete` — usuwa NPC.
- `/bnpc 1 test` — uruchamia dialog testowo bez klikania NPC.

Dialog testowy jest już w `src/main/resources/config.yml`: NPC 1, Kowal, pyta o pomoc, a odpowiedź `a` prowadzi do prośby o diamentowy kilof. Wybór odpowiedzi wpisz na czacie jako literę, np. `a`.

Po pierwszym uruchomieniu edytuj `plugins/Bnpc/config.yml`; po zmianie pliku użyj `/reload` tylko na testowym serwerze lub zrestartuj serwer.
