import urllib.request
import urllib.parse
import urllib.error
import json
import sys
import os

def search_github(query, token=None):
    url = f"https://api.github.com/search/code?q={urllib.parse.quote(query)}"
    headers = {
        "Accept": "application/vnd.github.v3+json",
        "User-Agent": "Astronima-Science-AI"
    }
    if token:
        headers["Authorization"] = f"token {token}"
        
    req = urllib.request.Request(url, headers=headers)
    try:
        with urllib.request.urlopen(req) as response:
            data = json.loads(response.read().decode())
            return data
    except urllib.error.HTTPError as e:
        print(f"HTTP Error: {e.code} {e.reason}")
        if e.code == 403:
            print("Rate limit exceeded or unauthorized. Consider setting GITHUB_TOKEN environment variable.")
        return None
    except Exception as e:
        print(f"Error: {e}")
        return None

def main():
    token = os.environ.get("GITHUB_TOKEN")
    
    target_class = "LevelRenderer"
    if len(sys.argv) > 1:
        target_class = sys.argv[1]
        
    print(f"[*] Phase A: Literature Insights")
    print(f"[*] Searching GitHub for Mixin hooks related to: {target_class}")
    
    # Query: files containing the target class and Mixin import, in Java language
    query = f"{target_class} import org.spongepowered.asm.mixin.Mixin language:java"
    
    data = search_github(query, token)
    if data and 'items' in data:
        items = data['items']
        print(f"[+] Found {len(items)} potential reference implementations.")
        
        for i, item in enumerate(items[:5]): # show top 5
            repo = item['repository']['full_name']
            path = item['path']
            html_url = item['html_url']
            print(f"\n--- Result {i+1} ---")
            print(f"Repo: {repo}")
            print(f"File: {path}")
            print(f"URL:  {html_url}")
    else:
        print("[-] No results found or an error occurred.")

if __name__ == "__main__":
    main()
