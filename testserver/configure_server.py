import json
import sys
import time
import urllib.error
import urllib.request


class TestServer:
    CLIENT = 'MediaBrowser Client="setup", Device="setup", DeviceId="setup", Version="1"'

    def __init__(self, base_url):
        self.base_url = base_url
        self.token = None

    def configure(self):
        self.wait_until_ready()
        self.complete_wizard()
        self.log_in()
        self.create_library()

    def wait_until_ready(self):
        for _ in range(40):
            try:
                return self.send_request("GET", "/Startup/Configuration")
            except (urllib.error.URLError, ConnectionError, json.JSONDecodeError):
                time.sleep(1)
        raise SystemExit("server did not start")

    def complete_wizard(self):
        self.send_request("POST", "/Startup/Configuration", {"UICulture": "nl", "MetadataCountryCode": "NL", "PreferredMetadataLanguage": "nl"})
        self.send_request("GET", "/Startup/User")
        self.send_request("POST", "/Startup/User", {"Name": "test", "Password": "test"})
        self.send_request("POST", "/Startup/Complete", {})

    def log_in(self):
        self.token = self.send_request("POST", "/Users/AuthenticateByName", {"Username": "test", "Pw": "test"})["AccessToken"]

    def create_library(self):
        options = {"LibraryOptions": {"PathInfos": [{"Path": "/media"}], "TypeOptions": []}}
        self.send_request("POST", "/Library/VirtualFolders?name=Films%20en%20series&refreshLibrary=true", options)

    def count_videos(self):
        return self.send_request("GET", "/Items?recursive=true&limit=0&includeItemTypes=Movie,Video,Episode")["TotalRecordCount"]

    def send_request(self, method, path, body=None):
        request = urllib.request.Request(self.base_url + path, self.encode_body(body), self.build_headers(), method=method)
        with urllib.request.urlopen(request, timeout=20) as response:
            content = response.read()
        if not content:
            return None
        return json.loads(content)

    def encode_body(self, body):
        if body is None:
            return None
        return json.dumps(body).encode()

    def build_headers(self):
        authorization = self.CLIENT
        if self.token is not None:
            authorization += f', Token="{self.token}"'
        return {"Authorization": authorization, "Content-Type": "application/json"}


server = TestServer(sys.argv[1])
server.configure()
time.sleep(25)
print(f"{server.count_videos()} videos found so far")
