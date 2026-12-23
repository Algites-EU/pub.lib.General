package eu.algites.lib.naming.convention.profile.algites;

import eu.algites.lib.naming.convention.AIiNameComponentValue;
import eu.algites.lib.naming.convention.AIcdSingleNameComponentValue;
import eu.algites.lib.naming.convention.AIcdMultipleNameComponentValue;
import eu.algites.lib.naming.convention.impl.standard.AIcNameConventionCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Native Java checks for YAML composition resolution, parsing and ownership selection. */
public final class AItcNameConventionCatalogTest {

    /** All Java profiles classify their generated names uniquely, including data-marker prefixes. */
    @Test
    public void AIcAllJavaProfilesAndAmbiguities() throws Exception {
        AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.loadResource("algites-java-name-conventions.yml");
        Assert.assertEquals(locCatalog.getNameConventionIds(Set.of("file_name_stem", "file_name_suffix")).size(), 32);
        for (String locName : locCatalog.getNameConventionIds(Set.of("file_name_stem", "file_name_suffix"))) {
            Map<String, AIiNameComponentValue> locVars = AIiNameComponentValue.singleValues(Map.of("identifier", "Customer", "version", "2"));
            String locFilename = locCatalog.composeNameValue(locName, "file_name_stem", locVars)
                    + locCatalog.composeNameValue(locName, "file_name_suffix", locVars);
            Assert.assertEquals(locCatalog.recognizeFilename(locFilename, null).conventionName(), locName);
        }
        Assert.assertEquals(locCatalog.recognizeFilename("AIigCustomer_1.java", null).conventionName(),
                "algites-java-gen-intf-versioned-file-name_1");
        Assert.assertEquals(locCatalog.recognizeFilename("AIigdCustomer_1.java", null).conventionName(),
                "algites-java-gen-data-intf-versioned-file-name_1");
        Assert.assertNull(locCatalog.recognizeFilename("AIig__Payment_1.java", null));
        Assert.assertEquals(locCatalog.recognizeFilename("AIigXePayment_1.java", null).conventionName(),
                "algites-java-gen-intf-versioned-file-name_1");
    }

    /** All Python convention names are interpreted natively by the JVM, without Python execution. */
    @Test
    public void AIcPythonCatalogOnJava() throws Exception {
        AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.loadResource("algites-python-name-conventions.yml");
        Assert.assertEquals(locCatalog.getNameConventionIds(Set.of("file_name_stem", "file_name_suffix")).size(), 32);
        Assert.assertEquals(locCatalog.recognizeFilename("aiig_customer_1.py", null).conventionName(),
                "algites-python-gen-intf-versioned-file-name_1");
        Assert.assertNull(locCatalog.recognizeFilename("aiig__payment_1.py", null));
        Assert.assertEquals(locCatalog.recognizeFilename("aiig_xe_payment_1.py", null).conventionName(),
                "algites-python-gen-intf-versioned-file-name_1");
    }

    /** Cleanup removes only matching generated output files across package subdirectories. */
    @Test
    public void AIcCleanOnlyOwnRole() throws Exception {
        AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.loadResource("algites-java-name-conventions.yml");
        Path locRoot = Files.createTempDirectory("algites-naming-catalog-test");
        try {
            Path locNested = Files.createDirectories(locRoot.resolve("eu/algites/test"));
            for (String locName : new String[]{"AIigCustomer_1.java", "AIigdCustomer_1.java", "AIcgdCustomer_1.java"})
                Files.writeString(locNested.resolve(locName), "test");
            var locDeleted = locCatalog.clean(locRoot, Set.of("algites-java-gen-intf-versioned-file-name_1"));
            Assert.assertEquals(locDeleted.size(), 1);
            Assert.assertFalse(Files.exists(locNested.resolve("AIigCustomer_1.java")));
            Assert.assertTrue(Files.exists(locNested.resolve("AIigdCustomer_1.java")));
        } finally {
            try (var locPaths = Files.walk(locRoot)) {
                for (Path locPath : locPaths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(locPath);
            }
        }
    }

    /** The declared YAML patterns render all three generator roles natively. */
    @Test
    public void AIcNativeRenderingUsesYaml() throws Exception {
        AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.loadResource("algites-java-name-conventions.yml");
        Map<String, AIiNameComponentValue> locValues = AIiNameComponentValue.singleValues(Map.of("identifier", "customer", "version", "1"));
        Assert.assertEquals(locCatalog.composeNameValue("algites-java-gen-intf-versioned-file-name_1", "type_name",
                locValues, java.util.Collections.singletonMap("identifier", "lower_kebab_case_1")), "AIigCustomer_1");
        Assert.assertEquals(locCatalog.composeNameValue("algites-java-gen-data-class-versioned-file-name_1", "type_name",
                locValues, java.util.Collections.singletonMap("identifier", "lower_kebab_case_1")), "AIcgdCustomer_1");
        Assert.assertEquals(locCatalog.composeNameValue("algites-java-gen-enum-versioned-file-name_1", "type_name",
                locValues, java.util.Collections.singletonMap("identifier", "lower_kebab_case_1")), "AIngCustomer_1");
    }

    /** Complete filenames have exactly one suffix and all profiles share parameter/local rules. */
    @Test
    public void AIcSourceElementConventionsAndCompleteFilenames() throws Exception {
        for (String locLanguage : new String[]{"java", "python"}) {
            AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.loadResource("algites-" + locLanguage + "-name-conventions.yml");
            boolean locJava = locLanguage.equals("java");
            String locIdentifier = locJava ? "CustomerAddress" : "customer_address";
            String locParameter = locJava ? "aCustomerAddress" : "a_customer_address";
            String locLocal = locJava ? "locCustomerAddress" : "loc_customer_address";
            String locSourceConvention = locJava ? "upper_camel_case_1" : "lower_snake_case_1";
            String locExtension = locJava ? ".java" : ".py";
            for (String locRole : locCatalog.getNameConventionIds(Set.of("file_name_stem", "file_name_suffix"))) {
                Map<String, AIiNameComponentValue> locNames = AIiNameComponentValue.singleValues(Map.of("identifier", locIdentifier, "version", "12"));
                Assert.assertEquals(locCatalog.composeNameValue(locRole, "method_parameter_name", locNames, java.util.Collections.singletonMap("identifier", locSourceConvention)), locParameter);
                Assert.assertEquals(locCatalog.composeNameValue(locRole, "local_variable_name", locNames, java.util.Collections.singletonMap("identifier", locSourceConvention)), locLocal);
                Assert.assertTrue(locCatalog.isNameValueMatchingConvention(locRole, "method_parameter_name", locParameter));
                Assert.assertTrue(locCatalog.isNameValueMatchingConvention(locRole, "local_variable_name", locLocal));
                Assert.assertFalse(locCatalog.isNameValueMatchingConvention(locRole, "method_parameter_name", locIdentifier));
                String locStem = locCatalog.composeNameValue(locRole, "file_name_stem", locNames, java.util.Collections.singletonMap("identifier", locSourceConvention));
                String locSuffix = locCatalog.composeNameValue(locRole, "file_name_suffix", locNames, java.util.Collections.singletonMap("identifier", locSourceConvention));
                Assert.assertEquals(locSuffix, locExtension);
                Assert.assertFalse(locStem.endsWith(locExtension));
                Assert.assertEquals(locCatalog.recognizeFilename(locStem + locSuffix, null).conventionName(),
                        locRole);
                Assert.assertNull(locCatalog.recognizeFilename(locStem + locSuffix + locSuffix, null));
            }
        }
    }

    /** Standard runtime catalogs are loadable from the compiled artifact classpath. */
    @Test
    public void AIcStandardCatalogResourceAvailable() throws Exception {
        Assert.assertEquals(AIcNameConventionCatalog.loadResource("algites-java-name-conventions.yml").getNameConventionIds(Set.of("file_name_stem", "file_name_suffix")).size(), 32);
        Assert.assertEquals(AIcNameConventionCatalog.loadResource("algites-python-name-conventions.yml").getNameConventionIds(Set.of("file_name_stem", "file_name_suffix")).size(), 32);
    }

    /** User-defined captures are extracted and reordered entirely through the example YAML catalogs. */
    @Test
    public void AIcCustomVariableCompositionExample() throws Exception {
        AIcNameConventionCatalog locSource = AIcNameConventionCatalog.loadResource("example-input.yml");
        AIcNameConventionCatalog locTarget = AIcNameConventionCatalog.loadResource("example-output.yml");
        String locInput = "customer_address--eu_west--beta--2.7.demo.schema";
        var locMatch = locSource.recognizeFilename(locInput, null);
        Assert.assertNotNull(locMatch);
        Assert.assertEquals(locMatch.variables().get("identifier"), new AIcdSingleNameComponentValue("customer_address"));
        Assert.assertEquals(locMatch.variables().get("region"), new AIcdSingleNameComponentValue("eu_west"));
        Assert.assertEquals(locMatch.variables().get("channel"), new AIcdSingleNameComponentValue("beta"));
        Assert.assertEquals(locMatch.variables().get("version"), new AIcdSingleNameComponentValue("2.7"));
        Assert.assertEquals(locMatch.variables().get("major"), new AIcdSingleNameComponentValue("2"));
        Assert.assertEquals(locMatch.variables().get("minor"), new AIcdSingleNameComponentValue("7"));
        String locOutputStem = locSource.convert(locInput.substring(0, locInput.length() - ".demo.schema".length()),
                "example-input-file-name_1", locTarget, "example-output-file-name_1", "file_name_stem");
        String locOutput = locOutputStem + locTarget.composeNameValue("example-output-file-name_1", "file_name_suffix",
                locMatch.variables());
        Assert.assertEquals(locOutput, "AIigCustomerAddress__beta__7-2__eu_west.java");
        Assert.assertEquals(locTarget.recognizeFilename(locOutput, null).variables().get("region"), new AIcdSingleNameComponentValue("eu_west"));
        Assert.assertNull(locTarget.recognizeFilename(locOutput + ".java", null));
    }

    /**
     * Confirms that the Java naming catalog reads generated-method metadata from
     * its distinct, enum-keyed mapping and continues to expose all six normalized
     * metadata roles through the shared naming API.
     *
     * @throws Exception if the temporary catalog cannot be created or parsed
     */
    @Test
    public void AIcGeneratedMethodSchemaMetadataNamespace() throws Exception {
        Path locCatalogFile = Files.createTempFile("algites-schema-metadata-naming", ".yml");
        try {
            Files.writeString(locCatalogFile, """
                    GeneratedDataObjectMethodNameConventions:
                      NameConventions:
                        NameConvention:
                          - name: example-methods_1
                            StructureNaming:
                              Rule:
                                - StructuralRoleId: standard_getter
                                  Value: getter
                                - StructuralRoleId: standard_setter
                                  Value: setter
                            SchemaMetadataNaming:
                              Rule:
                                - StructuralRoleId: schema_source_schema_url
                                  Value: $id
                                - StructuralRoleId: schema_source_schema_identifier
                                  Value: x-algites-schema-id
                                - StructuralRoleId: data_source_schema_url
                                  Value: $schema
                                - StructuralRoleId: data_source_schema_identifier
                                  Value: ''
                    """);
            AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.load(locCatalogFile);
            Assert.assertEquals(locCatalog.profileValue("example-methods_1", "SchemaMetadataNaming", "schema_source_schema_url"), "$id");
            Assert.assertEquals(locCatalog.profileValue("example-methods_1", "SchemaMetadataNaming", "data_source_schema_url"), "$schema");
            Assert.assertEquals(locCatalog.profileValue("example-methods_1", "SchemaMetadataNaming", "data_source_schema_version"), "");
            Files.writeString(locCatalogFile, """
                    GeneratedDataObjectMethodNameConventions:
                      NameConventions:
                        NameConvention:
                          - name: example-methods_1
                            StructureNaming:
                              Rule:
                                - StructuralRoleId: standard_getter
                                  Value: getter
                            SchemaMetadataNaming:
                              Rule:
                                - StructuralRoleId: schema_source_schema_url
                                  Value: $id
                                - StructuralRoleId: unsupported_metadata_role
                                  Value: bad
                    """);
            Assert.assertEquals(AIcNameConventionCatalog.load(locCatalogFile)
                    .profileValue("example-methods_1", "SchemaMetadataNaming", "unsupported_metadata_role"), "bad");
        } finally {
            Files.deleteIfExists(locCatalogFile);
        }
    }


    /**
     * Rejects incompatible inline segment alternatives during catalog load, before
     * a selected profile attempts to generate or parse a name.
     *
     * @throws Exception when a temporary catalog cannot be written or removed
     */
    @Test
    public void AIcSegmentKindControlsPermittedFields() throws Exception {
        for (String locBody : new String[] {
                "NameFragmentsSegmentValue:\n            Kind: identifier\n            Content:\n              Value: Hello",
                "NameFragmentsSegmentValue:\n            Kind: version\n            Content:\n              Value: 1",
                "NameFragmentsSegmentValue:\n            Kind: variable\n            Content:\n              NameRegexp:\n                Name: region",
                "NameFragmentsSegmentValue:\n            Kind: constant_string\n            Content:\n              Value: X\n              CustomConventionRegexp: Y",
                "NameFragmentsSegmentReference:\n            Ref: another\n            Kind: constant_string",
                "NameFragmentsSegmentValue:\n            Kind: identifier\n            Content:\n              Convention: upper_camel_case_1\n              CustomConventionRegexp: '(?<identifier>[a-z]+)'"
        }) {
            Path locFile = Files.createTempFile("algites-invalid-segment", ".yml");
            try {
                Files.writeString(locFile, "NameCompositions:\n  NameComposition:\n    - NameCompositionId: segment\n"
                        + "      Segments:\n        - " + locBody + "\n");
                Assert.expectThrows(IllegalArgumentException.class,
                        () -> AIcNameConventionCatalog.load(locFile));
            } finally {
                Files.deleteIfExists(locFile);
            }
        }
    }

    /**
     * An inline variable regular expression must compile under Java's regex engine.
     *
     * @throws Exception when a temporary catalog cannot be written or removed
     */
    @Test
    public void AIcCustomConventionRegexpIsValidatedEagerly() throws Exception {
        for (String locCustom : new String[] {
                "(?<identifier>[a-z]+",
                "(?<identifier>[a-z]+)(?<identifier>[0-9]+)"
        }) {
            Path locFile = Files.createTempFile("algites-invalid-regexp", ".yml");
            try {
                Files.writeString(locFile, "NameCompositions:\n  NameComposition:\n"
                        + "    - NameCompositionId: segment\n      Segments:\n"
                        + "        - NameFragmentsSegmentValue:\n"
                        + "            Kind: variable\n"
                        + "            Content:\n"
                        + "              NameRegexp:\n                Name: identifier\n                Regexp: '" + locCustom + "'\n");
                try {
                    AIcNameConventionCatalog.load(locFile);
                    Assert.fail("Invalid custom regexp was accepted: " + locCustom);
                } catch (IllegalArgumentException locExpected) {
                    Assert.assertTrue(locExpected.getMessage().contains("segment"), locExpected.getMessage());
                }
            } finally {
                Files.deleteIfExists(locFile);
            }
        }
        Path locFile = Files.createTempFile("algites-valid-regexp", ".yml");
        try {
            Files.writeString(locFile, "NameCompositions:\n  NameComposition:\n"
                    + "    - NameCompositionId: segment\n      Segments:\n"
                    + "        - NameFragmentsSegmentValue:\n"
                    + "            Kind: variable\n"
                    + "            Content:\n"
                    + "              NameRegexp:\n                Name: identifier\n                Regexp: '[a-z]+'\n"
                    + "SourceStructureNameConventions:\n  NameConventions:\n"
                    + "    NameConvention:\n      - name: profile\n"
                    + "        ContainerStructureType: interface\n"
                    + "        StructureNaming:\n          Rule:\n"
                    + "            - StructuralRoleId: type_name\n              Value: segment\n");
            AIcNameConventionCatalog locCatalog = AIcNameConventionCatalog.load(locFile);
            Assert.assertEquals(locCatalog.extractVariableValues("profile", "type_name", "customer")
                    .get("identifier"), new AIcdSingleNameComponentValue("customer"));
        } finally {
            Files.deleteIfExists(locFile);
        }
    }

    @Test
    public void AIcOptionallyQualifiedEnumCodes() throws Exception {
        for (String locLanguage : new String[]{"jsondef", "yamldef", "xmldef"}) {
            var locCatalog = AIcNameConventionCatalog.loadResource("algites-" + locLanguage + "-name-conventions.yml");
            String locProfile = "algites-" + locLanguage + "-schema-versioned-file-name_1";
            for (String locCode : new String[]{"ready", "java:kotlin_compilation", "java:gradle:plugin_development"}) {
                Assert.assertEquals(locCatalog.extractVariableValues(locProfile, "enum_item_name", locCode).get("identifier"), new AIcdSingleNameComponentValue(locCode));
                Assert.assertEquals(locCatalog.convertVariableValueBetweenConventions(locCode,
                        "optionally_qualified_lower_snake_case_1", "upper_snake_case_1"),
                        locCode.replace(":", "__").toUpperCase(java.util.Locale.ROOT));
            }
            Assert.expectThrows(IllegalArgumentException.class, () -> locCatalog.composeNameValue(locProfile,
                    "enum_item_name", AIiNameComponentValue.singleValues(Map.of("identifier", "java::compile"))));
        }
    }

    /** Both value variants are immutable, and scalar segments never flatten sequences. */
    @Test
    public void AIcTypedNameComponents() throws Exception {
        var locCatalog = AIcNameConventionCatalog.loadResource("algites-java-name-conventions.yml");
        String locProfile = "algites-java-gen-intf-versioned-file-name_1";
        var locMatch = locCatalog.recognizeFilename("AIigCustomer_2.java", Set.of(locProfile));
        Assert.assertNotNull(locMatch);
        var locValues = locCatalog.extractVariableValues(locProfile, "type_name", "AIigCustomer_2");
        Assert.assertEquals(locValues, locMatch.variables());
        Assert.assertEquals(locValues.get("identifier"), new AIcdSingleNameComponentValue("Customer"));
        Assert.assertEquals(AIiNameComponentValue.requireSingleValue(locValues, "version"), "2");
        Assert.assertNull(AIiNameComponentValue.singleValueOrNull(locValues, "absent"));
        Assert.assertEquals(locCatalog.composeNameValue(locProfile, "type_name", locValues), "AIigCustomer_2");
        Assert.expectThrows(IllegalArgumentException.class,
                () -> AIiNameComponentValue.requireSingleValue(locValues, "absent"));

        var locSource = new java.util.ArrayList<>(java.util.List.of("a", "b", "a"));
        var locMultiple = new AIcdMultipleNameComponentValue(locSource);
        locSource.clear();
        Assert.assertEquals(locMultiple.getValues(), java.util.List.of("a", "b", "a"));
        Assert.expectThrows(UnsupportedOperationException.class, () -> locMultiple.getValues().add("c"));
        Assert.expectThrows(NullPointerException.class, () -> new AIcdSingleNameComponentValue(null));
        Assert.expectThrows(NullPointerException.class, () -> new AIcdMultipleNameComponentValue(null));

        var locExtended = new java.util.HashMap<>(locValues);
        locExtended.put("unused", locMultiple);
        Assert.assertEquals(locCatalog.composeNameValue(locProfile, "type_name", locExtended), "AIigCustomer_2");
        Assert.assertSame(locExtended.get("unused"), locMultiple);
        for (var locItems : java.util.List.of(java.util.List.<String>of(),
                java.util.List.of("Customer"), java.util.List.of("Customer", "Address"))) {
            locExtended.put("identifier", new AIcdMultipleNameComponentValue(locItems));
            var locError = Assert.expectThrows(IllegalArgumentException.class,
                    () -> locCatalog.composeNameValue(locProfile, "type_name", locExtended));
            Assert.assertTrue(locError.getMessage().contains("identifier"));
        }
        Assert.expectThrows(UnsupportedOperationException.class,
                () -> locMatch.variables().put("extra", locMultiple));
    }


    @Test
    public void arbitraryVariablesUseSameConvention() throws Exception {
        Path locFile = Files.createTempFile("generic-variables", ".yml");
        try {
            Files.writeString(locFile, """
                VariableConventions:
                  VariableConvention:
                    - name: word
                      Regexp: '[a-z]+'
                NameCompositions:
                  NameComposition:
                    - NameCompositionId: pair
                      Segments:
                        - NameFragmentsSegmentValue:
                            Kind: variable
                            Content:
                              NameConvention:
                                Name: region
                                Convention: word
                        - NameFragmentsSegmentValue:
                            Kind: constant_string
                            Content:
                              Value: /
                        - NameFragmentsSegmentValue:
                            Kind: variable
                            Content:
                              NameConvention:
                                Name: category
                                Convention: word
                SourceStructureNameConventions:
                  NameConventions:
                    NameConvention:
                      - name: pair
                        ContainerStructureType: interface
                        StructureNaming:
                          Rule:
                            - StructuralRoleId: type_name
                              Value: pair
                """);
            var locCatalog = AIcNameConventionCatalog.load(locFile);
            var locValues = locCatalog.extractVariableValues("pair", "type_name", "europe/account");
            Assert.assertEquals(locCatalog.resolveVariableConventionId("pair", "type_name", "region"), "word");
            Assert.assertEquals(locCatalog.composeNameValue("pair", "type_name", locValues, Map.of()), "europe/account");
            Assert.assertEquals(locValues.get("category"), new AIcdSingleNameComponentValue("account"));
        } finally {
            Files.deleteIfExists(locFile);
        }
    }
}
