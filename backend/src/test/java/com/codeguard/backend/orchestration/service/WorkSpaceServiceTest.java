package com.codeguard.backend.orchestration.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

public class WorkSpaceServiceTest {

    private static final WorkSpaceService service = new WorkSpaceService();

    @Test
    void runWorkSpaceService() throws IOException {

        Path sourceRepository = Paths.get(
                "C:\\Users\\death\\Desktop\\New folder\\TCSIPA");

        Path workSpace = service.createWorkSpace();

        try {

            assertTrue(
                    Files.exists(workSpace),
                    "WorkSpace should exist");

            assertTrue(
                    Files.isDirectory(workSpace));

            service.copyRepository(sourceRepository, workSpace);

            assertTrue(
                    Files.exists(workSpace.resolve("Securitytest.java")));

            assertTrue(
                    Files.exists(workSpace.resolve("Solution.java")));
        } finally {
            service.cleanup(workSpace);

            assertFalse(
                    Files.exists(workSpace));
        }

    }
}
