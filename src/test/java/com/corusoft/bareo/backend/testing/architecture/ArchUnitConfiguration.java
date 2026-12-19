/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.testing.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

public class ArchUnitConfiguration {

  public static final String BASE_PACKAGE = "com.corusoft.bareo.backend";

  /**
   * Loads the project classes for ArchUnit to find them
   */
  public static JavaClasses javaClassesLoader() {
    return new ClassFileImporter()
        .withImportOption(new ImportOption.DoNotIncludeTests())
        .withImportOption(new ImportOption.DoNotIncludeJars())
        .withImportOption(new ImportOption.DoNotIncludeArchives())
        .importPackages(BASE_PACKAGE);
  }

}
