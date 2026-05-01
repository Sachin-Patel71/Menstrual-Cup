import re
import os

target_dirs = [
    r"c:\Users\rajes\OneDrive\Desktop\Sem6\final\app\src\main\java",
    r"c:\Users\rajes\OneDrive\Desktop\Sem6\final\backend_mongo"
]

pattern = re.compile(
    r'(?P<string>"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|`(?:\\.|[^`\\])*`)|(?P<comment>/\*[^*]*\*+(?:[^/*][^*]*\*+)*/|//[^\n]*)', 
    re.DOTALL
)

def remove_comments(text):
    def replacer(match):
        if match.group('string'):
            return match.group('string')
        else:
            return '' # It's a comment
    
    # Remove the comments
    text_no_comments = pattern.sub(replacer, text)
    
    # Clean up empty lines that might have been left behind by line-comments
    cleaned_lines = []
    for line in text_no_comments.split('\n'):
        if line.strip() != '' or line == '': 
            # We want to keep intentional newlines but drop lines that became completely blank just due to stripping comments.
            # Actually, the safest is just to leave whitespace, but a basic cleanup looks nicer.
            pass
            
    return text_no_comments

files_modified = 0

for target_dir in target_dirs:
    for root, dirs, files in os.walk(target_dir):
        if "node_modules" in root or ".idea" in root or "build" in root:
            continue
        for file in files:
            if file.endswith(('.kt', '.js')):
                filepath = os.path.join(root, file)
                try:
                    with open(filepath, 'r', encoding='utf-8') as f:
                        content = f.read()
                    
                    new_content = remove_comments(content)
                    
                    if new_content != content:
                        with open(filepath, 'w', encoding='utf-8') as f:
                            f.write(new_content)
                        files_modified += 1
                except Exception as e:
                    print(f"Error processing {filepath}: {e}")

print(f"Done. Removed comments from {files_modified} files.")
