Требования

Реализовать copyTree(Path src, Path dst, List<String> includeGlobs, List<String> excludeGlobs, boolean followSymlinks, boolean preserveAttrs).
Поддержать “сухой” режим (флаг) — только вывод плана копирования.
Как должно работать

Обойти src через FileVisitor.
Применять PathMatcher("glob:…") к относительным путям.
При preserveAttrs=true переносить времена, размер, разрешения, владельца (где доступно).
При followSymlinks=false — копировать сам симлинк как ссылку; при true — содержимое.
Крайние случаи

Циклы из симлинков (обнаружение посещённых inode/fileKey).
Очень длинные пути/скрытые файлы.
Файлы “read-only”.
Частично совпадающие include/exclude (приоритет exclude).
