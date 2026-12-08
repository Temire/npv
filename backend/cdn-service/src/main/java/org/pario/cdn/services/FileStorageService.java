package org.pario.cdn.services;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class FileStorageService {

  @Autowired
  public FileStorageService(Environment env) {
        Path fileStorageLocation = Paths.get(env.getProperty("app.cdn.dir", System.getProperty("user.home") + "/.npv/cdn"))
                .toAbsolutePath().normalize();

    try {
      Files.createDirectories(fileStorageLocation);
    } catch (Exception ex) {
      throw new RuntimeException(
          "Could not create the directory where the uploaded files will be stored.", ex);
    }
  }
}