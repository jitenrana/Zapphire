import os
import re
import shutil

files_to_process = [
    r"application-service\src\main\java\com\zaphire2\application_service\service\ApplicationService.java",
    r"application-service\src\main\java\com\zaphire2\application_service\service\FileStorageService.java",
    r"job-service\src\main\java\com\zaphire2\job_service\service\JobService.java",
    r"notification-service\src\main\java\com\zaphire2\notification_service\service\EmailService.java",
    r"screening-service\src\main\java\com\zaphire2\screening_service\service\ResumeScreeningService.java"
]

for file_path in files_to_process:
    if not os.path.exists(file_path):
        continue
    
    with open(file_path, 'r', encoding='utf-8') as f:
        content = f.read()
    
    # Extract package
    package_match = re.search(r'package\s+([^;]+);', content)
    package_name = package_match.group(1) if package_match else ""
    
    # Extract imports
    imports = re.findall(r'^import\s+[^;]+;', content, re.MULTILINE)
    imports_str = '\n'.join(imports)
    
    # Extract class name
    class_match = re.search(r'public\s+class\s+(\w+)', content)
    if not class_match:
        continue
    class_name = class_match.group(1)
    
    # Find all public methods (very simple regex, assumes standard formatting)
    # Matches: public [type parameters] <Return Type> <Method Name>(<args>) [throws ...] {
    # We only want the signature ending with ;
    methods = []
    # A heuristic approach to find method signatures
    method_pattern = re.compile(r'^\s*(?:@Transactional[^\n]*\n\s*)*public\s+(?!class)(?!interface)(?!enum)([\w\<\>\[\]\s,\?]+)\s+(\w+)\s*\(([^)]*)\)(?:\s*throws\s+[\w\s,]+)?\s*\{', re.MULTILINE)
    
    for match in method_pattern.finditer(content):
        return_type = match.group(1).strip()
        # if it's a constructor, skip
        if match.group(2) == class_name:
            continue
        method_name = match.group(2)
        args = match.group(3)
        signature = f"    {return_type} {method_name}({args});"
        # Fix generic spacing if needed
        signature = signature.replace('\n', ' ').replace('  ', ' ')
        methods.append(signature)
        
    interface_methods = '\n'.join(methods)
    
    interface_content = f"""package {package_name};

{imports_str}

public interface {class_name} {{
{interface_methods}
}}
"""
    
    # Rewrite original file as Impl
    impl_dir = os.path.join(os.path.dirname(file_path), 'impl')
    os.makedirs(impl_dir, exist_ok=True)
    
    impl_content = content.replace(f'package {package_name};', f'package {package_name}.impl;\n\nimport {package_name}.{class_name};')
    impl_content = impl_content.replace(f'public class {class_name}', f'public class {class_name}Impl implements {class_name}')
    # replace constructors
    impl_content = re.sub(fr'\bpublic {class_name}\s*\(', f'public {class_name}Impl(', impl_content)
    # replace loggers
    impl_content = impl_content.replace(f'{class_name}.class', f'{class_name}Impl.class')
    
    # Write interface
    with open(file_path, 'w', encoding='utf-8') as f:
        f.write(interface_content)
        
    # Write impl
    impl_file_path = os.path.join(impl_dir, f"{class_name}Impl.java")
    with open(impl_file_path, 'w', encoding='utf-8') as f:
        f.write(impl_content)

print("Refactoring complete.")
