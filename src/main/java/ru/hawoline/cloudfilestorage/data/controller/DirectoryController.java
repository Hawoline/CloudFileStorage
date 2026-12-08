package ru.hawoline.cloudfilestorage.data.controller;

import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.Result;
import io.minio.errors.*;
import io.minio.messages.Item;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import ru.hawoline.cloudfilestorage.data.PersonDetailsService;
import ru.hawoline.cloudfilestorage.data.entity.FileResponse;
import ru.hawoline.cloudfilestorage.data.entity.ResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("directory")
public class DirectoryController {
    private MinioClient minioClient;
    private final String bucketName = "user-files";
    private final String rootDirectory = "user";
    private final PersonDetailsService personDetailsService;

    @Autowired
    public DirectoryController(MinioClient minioClient, PersonDetailsService personDetailsService) {
        this.minioClient = minioClient;
        this.personDetailsService = personDetailsService;
    }

    @GetMapping
    public @ResponseBody List<ResourceResponse> getDirectoryInfo(@RequestParam("path") String path, Principal principal) {
        if (path == null) {
            path = "";
        }
        String pathToResource = getFullPathToResource(path, principal);
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucketName)
                        .prefix(pathToResource)
                        .recursive(false)
                        .build()
        );

        List<ResourceResponse> responses = new ArrayList<>();
        for (Result<Item> result: results) {
            try {
                Item item = result.get();
                if (item.isDir()) {
                    responses.add(new ResourceResponse(item.objectName(), item.objectName(), "FOLDER"));
                } else {
                    responses.add(new FileResponse(item.objectName(), item.objectName(), "FILE", item.size()));
                }
            } catch (ErrorResponseException e) {
                throw new RuntimeException(e);
            } catch (InsufficientDataException e) {
                throw new RuntimeException(e);
            } catch (InternalException e) {
                throw new RuntimeException(e);
            } catch (InvalidKeyException e) {
                throw new RuntimeException(e);
            } catch (InvalidResponseException e) {
                throw new RuntimeException(e);
            } catch (IOException e) {
                throw new RuntimeException(e);
            } catch (NoSuchAlgorithmException e) {
                throw new RuntimeException(e);
            } catch (ServerException e) {
                throw new RuntimeException(e);
            } catch (XmlParserException e) {
                throw new RuntimeException(e);
            }
        }

        return responses;
    }

    @PostMapping
    public @ResponseBody ResourceResponse createEmptyFolder(@RequestParam String path, Principal principal) {
        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(getFullPathToResource(path, principal))
                            .stream(new ByteArrayInputStream(new byte[]{}), 0, -1)
                            .build()
            );

            path = path.substring(0, path.length() - 1);
            return new ResourceResponse(path, path.substring(path.lastIndexOf("/") + 1), "FOLDER");
        } catch (ErrorResponseException e) {
            throw new RuntimeException(e);
        } catch (InsufficientDataException e) {
            throw new RuntimeException(e);
        } catch (InternalException e) {
            throw new RuntimeException(e);
        } catch (InvalidKeyException e) {
            throw new RuntimeException(e);
        } catch (InvalidResponseException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        } catch (ServerException e) {
            throw new RuntimeException(e);
        } catch (XmlParserException e) {
            throw new RuntimeException(e);
        }
    }

    private @NonNull String getFullPathToResource(String path, Principal principal) {
        return String.format("%s-%s-files/%s", rootDirectory, personDetailsService.loadUserByUsername(principal.getName()).getId(), path);
    }
}
