package ru.hawoline.cloudfilestorage.data.controller;

import io.minio.*;
import io.minio.errors.*;
import io.minio.messages.Item;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.hawoline.cloudfilestorage.data.PersonDetailsService;
import ru.hawoline.cloudfilestorage.data.entity.FileResponse;
import ru.hawoline.cloudfilestorage.data.entity.ResourceResponse;

import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/resource")
public class ResourceController {
    private MinioClient minioClient;
    private final String bucketName = "user-files";
    private final String rootDirectory = "user";
    private final PersonDetailsService personDetailsService;

    @Autowired
    public ResourceController(MinioClient minioClient, PersonDetailsService personDetailsService) {
        this.minioClient = minioClient;
        this.personDetailsService = personDetailsService;
    }

    @GetMapping
    public @ResponseBody ResourceResponse getResourceInfo(@RequestParam("path") String path, Principal principal) {
        try {
            InputStream stream =
                    minioClient.getObject(GetObjectArgs
                            .builder()
                            .bucket(bucketName)
                            .object(getFullPathToResource(path, principal))
                            .build());
            InputStreamResource resource = new InputStreamResource(stream);
            String name = path.substring(path.lastIndexOf("/"));
            if (name.lastIndexOf("/") == name.length() - 1) {
                return new ResourceResponse(path, name, "FOLDER");
            } else {
                return new FileResponse(path, name, "FILE", resource.contentLength());
            }

        } catch (ErrorResponseException | IOException | InvalidResponseException | NoSuchAlgorithmException |
                 ServerException | XmlParserException | InvalidKeyException | InternalException |
                 InsufficientDataException e) {
            throw new RuntimeException(e);
        }
    }

    @DeleteMapping()
    public ResponseEntity<Void> delete(@RequestParam("path") String path, Principal principal) {
        try {
            minioClient.removeObject(RemoveObjectArgs
                    .builder()
                    .bucket(bucketName)
                    .object(getFullPathToResource(path, principal))
                    .build());
            return ResponseEntity.ok().build();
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

    @PostMapping()
    public @ResponseBody ResourceResponse upload(@RequestParam MultipartFile file, @RequestParam("path") String path, Principal principal) {
        System.out.println(file.getOriginalFilename());
        try {
            String pathToResource = getFullPathToResource(path, principal);
            minioClient.putObject(PutObjectArgs
                    .builder()
                    .bucket(bucketName)
                    .object(pathToResource)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .build());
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

        if (file.getName().lastIndexOf("/") == file.getSize() - 1) {
            return new ResourceResponse(path, file.getOriginalFilename(), "FOLDER");
        } else {
            return new FileResponse(path, file.getOriginalFilename(), "FILE", file.getSize());
        }
    }

    @GetMapping(path = "/download")
    public ResponseEntity<Resource> download(@RequestParam("path") String path, Principal principal) {
        try {
            String pathInMinio = getFullPathToResource(path, principal);
            InputStream stream =
                    minioClient.getObject(GetObjectArgs
                            .builder()
                            .bucket(bucketName)
                            .object(pathInMinio)
                            .build());
            InputStreamResource resource = new InputStreamResource(stream);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", pathInMinio);
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(resource);
        } catch (ServerException e) {
            throw new RuntimeException(e);
        } catch (InsufficientDataException e) {
            throw new RuntimeException(e);
        } catch (ErrorResponseException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        } catch (InvalidKeyException e) {
            throw new RuntimeException(e);
        } catch (InvalidResponseException e) {
            throw new RuntimeException(e);
        } catch (XmlParserException e) {
            throw new RuntimeException(e);
        } catch (InternalException e) {
            throw new RuntimeException(e);
        }
    }

    @PostMapping("/move")
    public @ResponseBody ResourceResponse moveResource(@RequestParam String from, @RequestParam String to, Principal principal) {
        String sourcePath = getFullPathToResource(from, principal);
        String destinationPath = getFullPathToResource(to, principal);
        try {
            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(bucketName)
                            .object(destinationPath)
                            .source(
                                    CopySource.builder()
                                            .bucket(bucketName)
                                            .object(sourcePath)
                                            .build()
                            )
                            .build()
            );
            minioClient.removeObject(RemoveObjectArgs
                    .builder()
                    .bucket(bucketName)
                    .object(sourcePath)
                    .build());
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(destinationPath)
                            .build()
            );
            if (to.lastIndexOf("/") == from.length() - 1) {
                return new ResourceResponse(destinationPath, to, "FOLDER");
            } else {
                return new FileResponse(destinationPath, to, "FILE", stat.size());
            }
        } catch (ServerException e) {
            throw new RuntimeException(e);
        } catch (InsufficientDataException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        } catch (InvalidKeyException e) {
            throw new RuntimeException(e);
        } catch (XmlParserException e) {
            throw new RuntimeException(e);
        } catch (InternalException e) {
            throw new RuntimeException(e);
        } catch (ErrorResponseException e) {
            throw new RuntimeException(e);
        } catch (InvalidResponseException e) {
            throw new RuntimeException(e);
        }
    }

    @GetMapping("search")
    public @ResponseBody List<ResourceResponse> search(@RequestParam String query, Principal principal) {
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucketName)
                        .prefix(getFullPathToResource("", principal))
                        .recursive(true)
                        .build()
        );

        List<ResourceResponse> responses = new ArrayList<>();
        for (Result<Item> result: results) {
            try {
                Item item = result.get();
                String path = item.objectName();
                if (path.contains(query)) {
                    int lastIndexOfSlash = path.lastIndexOf("/");
                    String filename = path.substring(lastIndexOfSlash);
                    if (!filename.contains(query)) {
                        path = path.substring(0, lastIndexOfSlash - 1);
                        responses.add(new ResourceResponse(path, path.substring(path.lastIndexOf("/") + 1), "FOLDER"));
                    } else {
                        responses.add(new FileResponse(path, path.substring(lastIndexOfSlash + 1), "FILE", item.size()));
                    }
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

    private @NonNull String getFullPathToResource(String path, Principal principal) {
        return String.format("%s-%s-files/%s", rootDirectory, personDetailsService.loadUserByUsername(principal.getName()).getId(), path);
    }
}