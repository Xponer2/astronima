import os
import json
import sys

def check_json_file(filepath):
    try:
        with open(filepath, 'r', encoding='utf-8') as f:
            json.load(f)
        return True
    except json.JSONDecodeError as e:
        print(f"[ERROR] Invalid JSON in {filepath}: {e}")
        return False
    except Exception as e:
        print(f"[ERROR] Could not read {filepath}: {e}")
        return False

def validate_assets(base_dir):
    if not os.path.exists(base_dir):
        print(f"Directory {base_dir} does not exist.")
        return

    print(f"[*] Validating assets in {base_dir}...")
    
    error_count = 0
    warning_count = 0
    file_count = 0

    # Common misnamed directories in Minecraft modding
    bad_dirs = {
        'loot_table': 'loot_tables',
        'recipe': 'recipes',
        'tag': 'tags',
        'model': 'models',
        'texture': 'textures',
        'blockstate': 'blockstates',
        'advancement': 'advancements'
    }

    for root, dirs, files in os.walk(base_dir):
        # Check directory names
        for d in dirs:
            if d in bad_dirs:
                print(f"[WARNING] Suspicious directory name found: '{d}' at {root}. Did you mean '{bad_dirs[d]}'?")
                warning_count += 1
                
        # Check json files
        for f in files:
            if f.endswith('.json'):
                file_count += 1
                filepath = os.path.join(root, f)
                if not check_json_file(filepath):
                    error_count += 1

    print(f"[*] Validation complete. Checked {file_count} JSON files.")
    if error_count > 0 or warning_count > 0:
        print(f"[*] Found {error_count} errors and {warning_count} warnings.")
    else:
        print("[*] All assets valid! No errors or warnings.")
        
    return error_count == 0

if __name__ == "__main__":
    src_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources"))
    if not validate_assets(src_dir):
        sys.exit(1)
