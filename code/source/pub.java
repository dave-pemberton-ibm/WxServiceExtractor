

// -----( IS Java Code Template v1.2

import com.wm.data.*;
import com.wm.util.Values;
import com.wm.app.b2b.server.Service;
import com.wm.app.b2b.server.ServiceException;
// --- <<IS-START-IMPORTS>> ---
import com.wm.app.b2b.server.Package;
import com.wm.app.b2b.server.PackageManager;
import com.wm.app.b2b.server.ns.Namespace;
import com.wm.lang.ns.NSName;
import com.wm.lang.ns.NSNode;
import com.wm.lang.ns.NSService;
import com.wm.lang.ns.NSServiceType;
import com.wm.lang.ns.NSSignature;
import com.wm.lang.ns.NSField;
import com.wm.lang.ns.NSRecord;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
// --- <<IS-END-IMPORTS>> ---

public final class pub

{
	// ---( internal utility methods )---

	final static pub _instance = new pub();

	static pub _newInstance() { return new pub(); }

	static pub _cast(Object o) { return (pub)o; }

	// ---( server methods )---




	public static final void generateServiceDocs (IData pipeline)
        throws ServiceException
	{
		// --- <<IS-START(generateServiceDocs)>> ---
		// @sigtype java 3.5
		// [i] field:1:required packagesList
		// [i] field:0:required outputDirectory
		// [i] field:0:optional folderFilter
		// [o] field:0:required success
		// [o] field:0:required message
		// [o] field:1:required filesCreated
		// [o] field:0:required totalServices
		IDataCursor cursor = pipeline.getCursor();
		    
		    try {
		        // Get input parameters
		        String[] packageNames = IDataUtil.getStringArray(cursor, "packageNames");
		        String outputDirectory = IDataUtil.getString(cursor, "outputDirectory");
		        String folderFilter = IDataUtil.getString(cursor, "folderFilter");
		        
		        // Validate inputs
		        if (packageNames == null || packageNames.length == 0) {
		            throw new ServiceException("packageNames is required and must contain at least one package name");
		        }
		        
		        if (outputDirectory == null || outputDirectory.trim().isEmpty()) {
		            outputDirectory = "package-services-docs";
		        }
		        
		        // Create output directory
		        File outDir = new File(outputDirectory);
		        if (!outDir.exists()) {
		            outDir.mkdirs();
		        }
		        
		        // Process packages
		        Map<String, List<ServiceInfo>> servicesByFolder = new HashMap<>();
		        int totalServices = 0;
		        
		        for (String packageName : packageNames) {
		            Package pkg = PackageManager.getPackage(packageName);
		            if (pkg == null) {
		                System.out.println("Warning: Package not found: " + packageName);
		                continue;
		            }
		            
		            List<ServiceInfo> services = introspectPackage(pkg, folderFilter);
		            totalServices += services.size();
		            
		            // Group by folder
		            for (ServiceInfo service : services) {
		                String folder = service.getFolder();
		                servicesByFolder.computeIfAbsent(folder, k -> new ArrayList<>()).add(service);
		            }
		        }
		        
		        // Write JSON files
		        List<String> filesCreated = new ArrayList<>();
		        System.out.println("=".repeat(80));
		        System.out.println("Writing JSON files to: " + outDir.getAbsolutePath());
		        System.out.println("=".repeat(80));
		        
		        for (Map.Entry<String, List<ServiceInfo>> entry : servicesByFolder.entrySet()) {
		            String folder = entry.getKey();
		            List<ServiceInfo> services = entry.getValue();
		            
		            String filename = folder + ".json";
		            File outputFile = new File(outDir, filename);
		            
		            writeServicesJson(outputFile, folder, services);
		            String absolutePath = outputFile.getAbsolutePath();
		            filesCreated.add(absolutePath);
		            
		            // Print the full path of each file created
		            System.out.println("Created: " + absolutePath + " (" + services.size() + " services)");
		        }
		        
		        System.out.println("=".repeat(80));
		        System.out.println("Total files created: " + filesCreated.size());
		        System.out.println("Total services documented: " + totalServices);
		        System.out.println("=".repeat(80));
		        
		        // Set output
		        IDataUtil.put(cursor, "success", "true");
		        IDataUtil.put(cursor, "message", "Successfully generated documentation for " + totalServices + " services");
		        IDataUtil.put(cursor, "filesCreated", filesCreated.toArray(new String[0]));
		        IDataUtil.put(cursor, "totalServices", String.valueOf(totalServices));
		        
		    } catch (Exception e) {
		        IDataUtil.put(cursor, "success", "false");
		        IDataUtil.put(cursor, "message", "Error: " + e.getMessage());
		        throw new ServiceException(e);
		    } finally {
		        cursor.destroy();
		    }
		// --- <<IS-END>> ---

                
	}

	// --- <<IS-START-SHARED>> ---
	
	/**
	 * Introspect a package and extract all services
	 */
	private static List<ServiceInfo> introspectPackage(Package pkg, String folderFilter) {
	    List<ServiceInfo> services = new ArrayList<>();
	    
	    try {
	        // Get the package directory and look for the 'ns' subdirectory
	        File packageDir = pkg.getPackageDir();
	        if (packageDir == null || !packageDir.exists()) {
	            System.out.println("Skipping package " + pkg.getName() + " (package directory not found)");
	            return services;
	        }
	        
	        // The namespace directory is typically at <package>/ns/
	        File nsDir = new File(packageDir, "ns");
	        
	        if (nsDir.exists() && nsDir.isDirectory()) {
	            System.out.println("Scanning package: " + pkg.getName() + " at " + nsDir.getAbsolutePath());
	            // Recursively scan the namespace directory for services
	            scanNamespaceDirectory(nsDir, "", pkg, folderFilter, services);
	            System.out.println("Found " + services.size() + " services in package " + pkg.getName());
	        } else {
	            System.out.println("Skipping package " + pkg.getName() + " (no 'ns' directory found at " + nsDir.getAbsolutePath() + ")");
	        }
	        
	    } catch (Exception e) {
	        System.err.println("Error introspecting package " + pkg.getName() + ": " + e.getMessage());
	        e.printStackTrace();
	    }
	    
	    return services;
	}
	
	/**
	 * Recursively scan namespace directory for services
	 */
	private static void scanNamespaceDirectory(File dir, String currentPath, Package pkg,
	                                           String folderFilter, List<ServiceInfo> services) {
	    if (dir == null || !dir.exists() || !dir.isDirectory()) {
	        return;
	    }
	    
	    File[] files = dir.listFiles();
	    if (files == null) {
	        return;
	    }
	    
	    for (File file : files) {
	        if (file.isDirectory()) {
	            // Recursively scan subdirectories
	            String newPath = currentPath.isEmpty() ? file.getName() : currentPath + "." + file.getName();
	            scanNamespaceDirectory(file, newPath, pkg, folderFilter, services);
	        } else if (file.getName().equals("node.ndf")) {
	            // Found a service node
	            try {
	                // Convert path to service name (e.g., "pub.client.connect" -> "pub.client:connect")
	                String serviceName = currentPath;
	                int lastDot = serviceName.lastIndexOf('.');
	                if (lastDot > 0) {
	                    serviceName = serviceName.substring(0, lastDot) + ":" + serviceName.substring(lastDot + 1);
	                }
	                
	                // Create NSName and get the service
	                NSName nsName = NSName.create(serviceName);
	                NSService service = Namespace.getService(nsName);
	                
	                if (service != null) {
	                    
	                    // Extract folder from service name
	                    String folder = extractFolder(serviceName);
	                    
	                    // Apply folder filter if specified
	                    if (folderFilter != null && !folderFilter.trim().isEmpty()) {
	                        if (!folder.equalsIgnoreCase(folderFilter) &&
	                            !serviceName.toLowerCase().contains(folderFilter.toLowerCase())) {
	                            continue;
	                        }
	                    }
	                    
	                    // Get service signature
	                    NSSignature signature = service.getSignature();
	                    
	                    // Extract inputs
	                    List<ParameterInfo> inputs = extractParameters(signature.getInput());
	                    
	                    // Extract outputs
	                    List<ParameterInfo> outputs = extractParameters(signature.getOutput());
	                    
	                    // Get service comment/description
	                    String description = service.getComment();
	                    if (description == null || description.trim().isEmpty()) {
	                        description = "No description available";
	                    }
	                    
	                    ServiceInfo serviceInfo = new ServiceInfo(
	                        serviceName,
	                        folder,
	                        description,
	                        inputs,
	                        outputs,
	                        pkg.getName()
	                    );
	                    
	                    services.add(serviceInfo);
	                }
	            } catch (Exception e) {
	                System.err.println("Error processing service at " + currentPath + ": " + e.getMessage());
	            }
	        }
	    }
	}
	
	/**
	 * Extract folder name from service name
	 * Examples:
	 *   pub.client:connect -> CLIENT
	 *   pub:myService -> PUB
	 *   mycompany.utils:helper -> UTILS
	 */
	private static String extractFolder(String serviceName) {
	    // Split by colon to separate namespace from service name
	    String[] colonParts = serviceName.split(":");
	    if (colonParts.length > 0) {
	        String namespace = colonParts[0];
	        
	        // Split namespace by dots
	        String[] dotParts = namespace.split("\\.");
	        
	        if (dotParts.length >= 2) {
	            // Two or more levels: pub.client -> CLIENT
	            return dotParts[dotParts.length - 1].toUpperCase();
	        } else if (dotParts.length == 1) {
	            // Single level: pub -> PUB
	            return dotParts[0].toUpperCase();
	        }
	    }
	    
	    return "UNKNOWN";
	}
	
	/**
	 * Extract parameters from NSRecord
	 */
	private static List<ParameterInfo> extractParameters(NSRecord record) {
	    List<ParameterInfo> parameters = new ArrayList<>();
	    
	    if (record == null) {
	        return parameters;
	    }
	    
	    // Get fields from the record
	    NSField[] fields = record.getFields();
	    if (fields == null) {
	        return parameters;
	    }
	    
	    for (NSField field : fields) {
	        String name = field.getName();
	        String type = getFieldType(field);
	        String description = field.getComment();
	        boolean optional = field.isOptional();
	        
	        if (description == null || description.trim().isEmpty()) {
	            description = "No description available";
	        }
	        
	        ParameterInfo param = new ParameterInfo(name, type, description, optional);
	        parameters.add(param);
	        
	        // Note: Nested fields (for documents/records) could be recursively processed if needed
	    }
	    
	    return parameters;
	}
	
	/**
	 * Get field type as string
	 */
	private static String getFieldType(NSField field) {
	    // Get dimensions (0=scalar, 1=array, 2=table)
	    int dimensions = field.getDimensions();
	    
	    // Determine base type
	    String baseType;
	    
	    // Check if it's a record type (Document)
	    if (field.isRecordType(NSField.FIELD_RECORD)) {
	        baseType = "Document";
	    } else if (field.isRecordType(NSField.FIELD_RECORDREF)) {
	        baseType = "Document Reference";
	    } else {
	        // Get the type - could be a Java wrapper type
	        int javaWrapperType = field.getJavaWrapperType();
	        baseType = getJavaWrapperTypeName(javaWrapperType);
	    }
	    
	    // Add dimension suffix
	    if (dimensions == NSField.DIM_ARRAY) {
	        return baseType + " List";
	    } else if (dimensions == NSField.DIM_TABLE) {
	        return baseType + " Table";
	    } else {
	        return baseType;
	    }
	}
	
	/**
	 * Get readable name for Java wrapper type
	 */
	private static String getJavaWrapperTypeName(int wrapperType) {
	    // Map Java wrapper types to readable names
	    // Based on com.wm.util.JavaWrapperType constants
	    switch (wrapperType) {
	        case 1: // JAVA_TYPE_BOOLEAN
	            return "Boolean";
	        case 2: // JAVA_TYPE_BYTE
	            return "Byte";
	        case 3: // JAVA_TYPE_CHARACTER
	            return "Character";
	        case 4: // JAVA_TYPE_DOUBLE
	            return "Double";
	        case 5: // JAVA_TYPE_FLOAT
	            return "Float";
	        case 6: // JAVA_TYPE_INTEGER
	            return "Integer";
	        case 7: // JAVA_TYPE_LONG
	            return "Long";
	        case 8: // JAVA_TYPE_SHORT
	            return "Short";
	        case 9: // JAVA_TYPE_DATE
	            return "Date";
	        case 10: // JAVA_TYPE_byte_ARRAY
	            return "byte[]";
	        case 11: // JAVA_TYPE_BIG_DECIMAL
	            return "BigDecimal";
	        case 12: // JAVA_TYPE_BIG_INTEGER
	            return "BigInteger";
	        case 13: // JAVA_TYPE_XOP_OBJECT
	            return "XOPObject";
	        case 0: // JAVA_TYPE_UNKNOWN
	        default:
	            return "String"; // Default to String for unknown types
	    }
	}
	
	/**
	 * Write services to JSON file
	 */
	private static void writeServicesJson(File outputFile, String folder, List<ServiceInfo> services) 
	        throws IOException {
	    
	    StringBuilder json = new StringBuilder();
	    json.append("{\n");
	    json.append("  \"folder\": \"").append(escapeJson(folder)).append("\",\n");
	    json.append("  \"total_services\": ").append(services.size()).append(",\n");
	    json.append("  \"services\": [\n");
	    
	    for (int i = 0; i < services.size(); i++) {
	        ServiceInfo service = services.get(i);
	        json.append("    {\n");
	        json.append("      \"name\": \"").append(escapeJson(service.getName())).append("\",\n");
	        json.append("      \"folder\": \"").append(escapeJson(service.getFolder())).append("\",\n");
	        json.append("      \"description\": \"").append(escapeJson(service.getDescription())).append("\",\n");
	        
	        // Inputs
	        json.append("      \"inputs\": [\n");
	        List<ParameterInfo> inputs = service.getInputs();
	        for (int j = 0; j < inputs.size(); j++) {
	            ParameterInfo param = inputs.get(j);
	            json.append("        {\n");
	            json.append("          \"name\": \"").append(escapeJson(param.getName())).append("\",\n");
	            json.append("          \"type\": \"").append(escapeJson(param.getType())).append("\",\n");
	            json.append("          \"description\": \"").append(escapeJson(param.getDescription())).append("\",\n");
	            json.append("          \"optional\": ").append(param.isOptional()).append("\n");
	            json.append("        }");
	            if (j < inputs.size() - 1) json.append(",");
	            json.append("\n");
	        }
	        json.append("      ],\n");
	        
	        // Outputs
	        json.append("      \"outputs\": [\n");
	        List<ParameterInfo> outputs = service.getOutputs();
	        for (int j = 0; j < outputs.size(); j++) {
	            ParameterInfo param = outputs.get(j);
	            json.append("        {\n");
	            json.append("          \"name\": \"").append(escapeJson(param.getName())).append("\",\n");
	            json.append("          \"type\": \"").append(escapeJson(param.getType())).append("\",\n");
	            json.append("          \"description\": \"").append(escapeJson(param.getDescription())).append("\",\n");
	            json.append("          \"optional\": ").append(param.isOptional()).append("\n");
	            json.append("        }");
	            if (j < outputs.size() - 1) json.append(",");
	            json.append("\n");
	        }
	        json.append("      ],\n");
	        
	        json.append("      \"source_package\": \"").append(escapeJson(service.getSourcePackage())).append("\"\n");
	        json.append("    }");
	        if (i < services.size() - 1) json.append(",");
	        json.append("\n");
	    }
	    
	    json.append("  ]\n");
	    json.append("}\n");
	    
	    // Write to file
	    try (FileWriter writer = new FileWriter(outputFile)) {
	        writer.write(json.toString());
	    }
	}
	
	/**
	 * Escape special characters for JSON
	 */
	private static String escapeJson(String str) {
	    if (str == null) return "";
	    return str.replace("\\", "\\\\")
	              .replace("\"", "\\\"")
	              .replace("\n", "\\n")
	              .replace("\r", "\\r")
	              .replace("\t", "\\t");
	}
	
	/**
	 * Inner class to hold service information
	 */
	private static class ServiceInfo {
	    private final String name;
	    private final String folder;
	    private final String description;
	    private final List<ParameterInfo> inputs;
	    private final List<ParameterInfo> outputs;
	    private final String sourcePackage;
	    
	    public ServiceInfo(String name, String folder, String description, 
	                      List<ParameterInfo> inputs, List<ParameterInfo> outputs,
	                      String sourcePackage) {
	        this.name = name;
	        this.folder = folder;
	        this.description = description;
	        this.inputs = inputs;
	        this.outputs = outputs;
	        this.sourcePackage = sourcePackage;
	    }
	    
	    public String getName() { return name; }
	    public String getFolder() { return folder; }
	    public String getDescription() { return description; }
	    public List<ParameterInfo> getInputs() { return inputs; }
	    public List<ParameterInfo> getOutputs() { return outputs; }
	    public String getSourcePackage() { return sourcePackage; }
	}
	
	/**
	 * Inner class to hold parameter information
	 */
	private static class ParameterInfo {
	    private final String name;
	    private final String type;
	    private final String description;
	    private final boolean optional;
	    
	    public ParameterInfo(String name, String type, String description, boolean optional) {
	        this.name = name;
	        this.type = type;
	        this.description = description;
	        this.optional = optional;
	    }
	    
	    public String getName() { return name; }
	    public String getType() { return type; }
	    public String getDescription() { return description; }
	    public boolean isOptional() { return optional; }
	}	
		
	// --- <<IS-END-SHARED>> ---
}

