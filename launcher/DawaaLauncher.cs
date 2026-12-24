// Dawaa.exe: one click starts the whole system in Docker and opens the web app.
//   Dawaa.exe          start (or restart) everything
//   Dawaa.exe stop     stop everything, keeping the data
// Build (from the repository root): launcher\build.bat
using System;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Threading;

class DawaaLauncher
{
    const string Url = "http://localhost:3000";
    const string Compose = "compose -f docker-compose.yml -f docker-compose.demo.yml ";
    const string PharmacistPassword = "Pharma-12345";
    const string AdminPassword = "Admin-12345";
    static string root;
    static string pharmacistPassword = PharmacistPassword;   // replaced by what .env says
    static string adminPassword = AdminPassword;
    static string docker = "docker";

    static int Main(string[] args)
    {
        root = AppDomain.CurrentDomain.BaseDirectory;
        Console.Title = "Dawaa";
        try
        {
            if (!File.Exists(Path.Combine(root, "docker-compose.demo.yml")))
                throw new Exception("Dawaa.exe must stay in the Dawaa project folder (docker-compose.demo.yml not found next to it).");
            string bundled = Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles) + @"\Docker\Docker\resources\bin\docker.exe";
            if (File.Exists(bundled)) docker = bundled;

            EnsureDockerRunning();
            EnsureEnvFile();
            pharmacistPassword = FromEnv("DAWAA_PHARMACIST_PASSWORD", PharmacistPassword);
            adminPassword = FromEnv("DAWAA_ADMIN_PASSWORD", AdminPassword);

            if (args.Length > 0 && args[0].ToLower() == "stop")
            {
                Run(Compose + "down");
                Say("Stopped. Your data is kept.");
                return Finish(0);
            }

            Say("Building and starting the services. The FIRST run downloads and builds everything (needs internet, several minutes).");
            if (Run(Compose + "up -d --build") != 0)
            {
                Say("WARNING: the build failed (no internet?). Trying to start the images built last time...");
                if (Run(Compose + "up -d --no-build") != 0) throw new Exception("Docker Compose could not start the system. See the messages above.");
            }

            WaitUntilReady();

            Say("");
            Say("Dawaa is ready:        " + Url);
            Say("Service registry:      http://localhost:8761");
            Say("Pharmacist login:      pharmacist@dawaa.local  /  " + pharmacistPassword);
            Say("Administrator login:   admin@dawaa.local  /  " + adminPassword);
            Say("Customers register in the app.");
            Process.Start(Url);

            Console.WriteLine();
            Console.Write("Type S and press Enter to STOP Dawaa, or just press Enter to close this window and keep it running: ");
            string answer = Console.ReadLine();
            if (answer != null && answer.Trim().ToLower() == "s")
            {
                Run(Compose + "down");
                Say("Stopped. Your data is kept.");
            }
            return 0;
        }
        catch (Exception e)
        {
            Say("");
            Say("ERROR: " + e.Message);
            return Finish(1);
        }
    }

    static void Say(string text) { Console.WriteLine(text); }

    static int Finish(int code)
    {
        Console.WriteLine("Press Enter to close.");
        Console.ReadLine();
        return code;
    }

    static int Run(string arguments) { return Run(arguments, false); }

    static int Run(string arguments, bool quiet)
    {
        var info = new ProcessStartInfo(docker, arguments);
        info.WorkingDirectory = root;
        info.UseShellExecute = false;
        info.RedirectStandardOutput = quiet;
        info.RedirectStandardError = quiet;
        using (var process = new Process())
        {
            process.StartInfo = info;
            if (quiet)
            {
                process.OutputDataReceived += delegate { };
                process.ErrorDataReceived += delegate { };
            }
            process.Start();
            if (quiet) { process.BeginOutputReadLine(); process.BeginErrorReadLine(); }
            process.WaitForExit();
            return process.ExitCode;
        }
    }

    static bool DockerAnswers()
    {
        try { return Run("info", true) == 0; }
        catch (System.ComponentModel.Win32Exception) { throw new Exception("Docker Desktop is not installed. Install it from docker.com, then run Dawaa.exe again."); }
    }

    static void EnsureDockerRunning()
    {
        if (DockerAnswers()) return;
        string desktop = Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles) + @"\Docker\Docker\Docker Desktop.exe";
        if (File.Exists(desktop)) Process.Start(desktop);
        Say("Waiting for Docker Desktop to start...");
        for (int i = 0; i < 60; i++)
        {
            Thread.Sleep(5000);
            if (DockerAnswers()) return;
        }
        throw new Exception("Docker did not start within 5 minutes. Open Docker Desktop, wait until it is running, then retry.");
    }

    // Written once. The database passwords are fixed on purpose: the MySQL volume outlives the project folder.
    static void EnsureEnvFile()
    {
        string path = Path.Combine(root, ".env");
        if (File.Exists(path)) return;
        var secret = new byte[48];
        using (var random = RandomNumberGenerator.Create()) random.GetBytes(secret);
        File.WriteAllText(path,
            "MYSQL_ROOT_PASSWORD=dawaa-demo-root\n" +
            "DB_PASSWORD=dawaa-demo-db\n" +
            "DAWAA_JWT_SECRET=" + Convert.ToBase64String(secret) + "\n" +
            "DAWAA_PHARMACIST_PASSWORD=" + PharmacistPassword + "\n" +
            "DAWAA_ADMIN_PASSWORD=" + AdminPassword + "\n" +
            "GATEWAY_FAILURE_RATE=0.0\n");
        Say("Created .env with the demo passwords.");
    }

    static string FromEnv(string name, string fallback)
    {
        foreach (string line in File.ReadAllLines(Path.Combine(root, ".env")))
        {
            if (!line.StartsWith(name + "=")) continue;
            string value = line.Substring(name.Length + 1).Trim().Trim('"', '\'');
            if (value != "") return value;
        }
        return fallback;
    }

    static string Fetch(string url, string jsonBody)
    {
        try
        {
            var request = (HttpWebRequest)WebRequest.Create(url);
            request.Timeout = 5000;
            request.Proxy = null;
            if (jsonBody != null)
            {
                request.Method = "POST";
                request.ContentType = "application/json";
                byte[] bytes = Encoding.UTF8.GetBytes(jsonBody);
                using (var stream = request.GetRequestStream()) stream.Write(bytes, 0, bytes.Length);
            }
            using (var response = request.GetResponse())
            using (var reader = new StreamReader(response.GetResponseStream()))
                return reader.ReadToEnd();
        }
        catch (WebException) { return null; }
        catch (IOException) { return null; }
    }

    // Ready = all services are registered, and login + catalog work through the web app's own address.
    static void WaitUntilReady()
    {
        string[] services = { "API-GATEWAY", "USER-SERVICE", "CATALOG-SERVICE", "PRESCRIPTION-SERVICE", "ORDER-SERVICE", "PAYMENT-GATEWAY" };
        Say("Waiting for all services to be ready...");
        string waitingFor = "Eureka";
        DateTime end = DateTime.Now.AddMinutes(5);
        while (DateTime.Now < end)
        {
            Thread.Sleep(5000);
            string apps = Fetch("http://localhost:8761/eureka/apps", null);
            if (apps == null) continue;
            waitingFor = "";
            foreach (string s in services)
                if (!apps.Contains("<name>" + s + "</name>")) waitingFor += s + " ";
            if (waitingFor != "") continue;
            waitingFor = "login through the gateway";
            string login = Fetch(Url + "/api/auth/login", "{\"email\":\"pharmacist@dawaa.local\",\"password\":\"" + pharmacistPassword.Replace("\\", "\\\\").Replace("\"", "\\\"") + "\"}");
            if (login == null) continue;
            int at = login.IndexOf("\"token\":\"");
            if (at < 0) continue;
            string token = login.Substring(at + 9, login.IndexOf('"', at + 9) - at - 9);
            waitingFor = "the drug catalog";
            if (!FetchAuthorized(Url + "/api/drugs", token)) continue;
            // Being registered is not enough: each service refreshes its list of the others a little later.
            Say("Letting the services find each other (20 seconds)...");
            Thread.Sleep(20000);
            return;
        }
        Run(Compose + "ps");
        Run(Compose + "logs --tail 30 user-service api-gateway catalog-service");
        throw new Exception("Not ready after 5 minutes, still waiting for: " + waitingFor +
            ". If the log shows a password error, .env does not match the database created earlier: copy the old .env into this folder, " +
            "or run  docker compose down -v  here (this ERASES the local Dawaa data) and start Dawaa.exe again.");
    }

    static bool FetchAuthorized(string url, string token)
    {
        try
        {
            var request = (HttpWebRequest)WebRequest.Create(url);
            request.Timeout = 5000;
            request.Proxy = null;
            request.Headers["Authorization"] = "Bearer " + token;
            using (request.GetResponse()) return true;
        }
        catch (WebException) { return false; }
    }
}
