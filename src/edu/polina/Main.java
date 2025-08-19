package edu.polina;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;

public class Main {
    public static void main(String[] args) throws IOException {

    }


    public static void copyTree(Path src, Path dst, List<String> includeGlobs, List<String> excludeGlobs,
                                boolean followSymlinks, boolean preserveAttrs) throws IOException {

        Set<FileVisitOption> options = followSymlinks ?
                EnumSet.of(FileVisitOption.FOLLOW_LINKS) : EnumSet.noneOf(FileVisitOption.class);

        Files.walkFileTree(src, options, Integer.MAX_VALUE, new SimpleFileVisitor<Path>() {
            private final Set<Object> visited = new HashSet<>();

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (followSymlinks && isLoop(attrs)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if (!matchesFilters(src.relativize(dir), includeGlobs, excludeGlobs)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }

                Path target = dst.resolve(src.relativize(dir));
                try {
                    Files.createDirectories(target);
                    if (preserveAttrs) {
                        copyAttrs(dir, target);
                    }
                } catch (IOException e) {
                    System.err.println("Ошибка создания папки: " + e.getMessage());
                }

                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (followSymlinks && isLoop(attrs)) {
                    return FileVisitResult.CONTINUE;
                }
                if (!matchesFilters(src.relativize(file), includeGlobs, excludeGlobs)) {
                    return FileVisitResult.CONTINUE;
                }

                Path target = dst.resolve(src.relativize(file));
                try {
                    Files.createDirectories(target.getParent());

                    if (Files.isSymbolicLink(file) && !followSymlinks) {
                        Files.createSymbolicLink(target, Files.readSymbolicLink(file));
                    } else {
                        Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                    }

                    if (preserveAttrs) {
                        copyAttrs(file, target);
                    }

                } catch (AccessDeniedException e) {
                    System.err.println("Нет прав доступа: " + file);
                } catch (FileSystemException e) {
                    System.err.println("Ошибка ФС: " + file);
                } catch (IOException e) {
                    System.err.println("Ошибка копирования: " + file);
                }

                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
                System.err.println("Ошибка обработки: " + file + " - " + exc.getMessage());
                return FileVisitResult.CONTINUE;
            }

            // Методы внутри анонимного класса для доступа к visited
            private boolean isLoop(BasicFileAttributes attrs) {
                Object key = attrs.fileKey();
                return key != null && !visited.add(key);
            }

            private boolean matchesFilters(Path relative, List<String> include, List<String> exclude) {
                String path = relative.toString().replace('\\', '/');

                // Exclude имеет приоритет
                for (String pattern : exclude) {
                    if (FileSystems.getDefault().getPathMatcher("glob:" + pattern).matches(Paths.get(path))) {
                        return false;
                    }
                }

                // Если нет include - разрешаем всё
                if (include.isEmpty()) {
                    return true;
                }


                // Проверяем include
                for (String pattern : include) {
                    if (FileSystems.getDefault().getPathMatcher("glob:" + pattern).matches(Paths.get(path))) {
                        return true;
                    }
                }

                return false;
            }

            private void copyAttrs(Path source, Path target) {
                try {
                    Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
                } catch (IOException e) {
                    System.err.println("⚠Ошибка копирования атрибутов: " + e.getMessage());
                }
            }
        });
    }

}