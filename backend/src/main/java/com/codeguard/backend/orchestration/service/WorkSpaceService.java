package com.codeguard.backend.orchestration.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

import com.codeguard.backend.exception.WorkSpaceCopyException;

public class WorkSpaceService {

    private static final String WORKSPACE_PREFIX = "codeguard-review";

    /***
     * Creates a new isolated temporay workspace
     */
    public Path createWorkSpace() throws IOException {
        return Files.createTempDirectory(WORKSPACE_PREFIX);
    }

    /***
     * Copies files from the local repository into the workspace.
     * 
     * This is only for our initial local integration test.
     */
    public void copyRepository(
            Path sourcePath,
            Path workSpace) throws IOException {

        if (!Files.isDirectory(sourcePath)) {

            throw new IllegalArgumentException(
                    "Source is not a directory: " + sourcePath);

        }

        if (!Files.isDirectory(workSpace)) {

            throw new IllegalArgumentException(
                    "WorkSpace is not a directory: " + workSpace);
        }

        try (Stream<Path> paths = Files.walk(sourcePath)) {

            paths.forEach(source -> {
                try {

                    Path relativePath = sourcePath.relativize(source);

                    Path target = workSpace.resolve(relativePath);

                    if (Files.isDirectory(source)) {

                        Files.createDirectories(target);

                    } else {
                        Files.copy(
                                source,
                                target,
                                StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {

                    throw new WorkSpaceCopyException(
                            "Failed to copy from source path: " + source,
                            e);
                }
            });
        }
    }

    /**
     * Delete the entire workspace
     * 
     * Clean up should be done to avoid clogging the server storage
     */

    public void cleanup(Path workspace) {

        if (workspace == null || !Files.exists(workspace)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(workspace)) {

            paths.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(path -> {

                        try {

                            Files.deleteIfExists(path);

                        } catch (Exception e) {

                            // TODO: handle exception
                        }

                    });
        }

        catch (IOException e) {
            // TODO: Handle Exception
        }
    }
}
