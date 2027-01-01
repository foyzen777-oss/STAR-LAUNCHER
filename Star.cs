using System;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Diagnostics;
using System.Net;
using System.Security.Cryptography;
using System.Windows.Forms;

class Star {
    static readonly string Root=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"StarLauncher");
    static readonly string JavaDir=Path.Combine(Root,"java21");
    static readonly string RuntimeUrl="https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_x64_windows_hotspot_21.0.13.1_2.zip";
    static string Hash(Stream stream) {
        using(var sha=SHA256.Create())return BitConverter.ToString(sha.ComputeHash(stream)).Replace("-","").ToLowerInvariant();
    }
    static string Java(string root) {
        if(!Directory.Exists(root))return null;
        foreach(string release in Directory.EnumerateFiles(root,"release",SearchOption.AllDirectories)){
            var folder=Path.GetDirectoryName(release);
            var exe=Path.Combine(folder,"bin","javaw.exe");
            var meta=File.ReadAllText(release);
            if(File.Exists(exe)&&File.Exists(Path.Combine(folder,"bin","keytool.exe"))&&meta.Contains("JAVA_VERSION=\"21.")&&meta.Contains("jdk.httpserver"))return exe;
        }
        return null;
    }
    static string Prepare(){
        string exe=Java(JavaDir)??Java(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".minecraft","runtime","java-runtime-delta","windows-x64"));
        if(exe!=null)return exe;
        using(var form=new Form()){
            form.Text="STAR LAUNCHER";form.Width=410;form.Height=130;form.StartPosition=FormStartPosition.CenterScreen;
            form.ControlBox=false;
            var label=new Label{Left=20,Top=30,Width=360,Text="Подготовка Java 21 для первого запуска…"};
            form.Controls.Add(label);
            Exception failure=null;
            form.Shown+=async (sender,ev)=>{
                try{
                    string zip=Path.Combine(Root,"temurin21.zip");
                    ServicePointManager.SecurityProtocol=SecurityProtocolType.Tls12;
                    using(var web=new WebClient()){
                        web.Headers.Add("User-Agent","StarLauncher/1");
                        web.DownloadProgressChanged+=(s,e)=>{label.Text="Загрузка Java 21   "+e.ProgressPercentage+"%";};
                        await web.DownloadFileTaskAsync(new Uri(RuntimeUrl),zip);
                    }
                    using(var file=File.OpenRead(zip)){
                        if(Hash(file)!="e15ee1e54a5a3b38027a09cedfa87bc3348d7dd3ce50866dd3d9671d7fffc6c1")
                            throw new Exception("Контрольная сумма Java не совпала.");
                    }
                    label.Text="Распаковка Java…";
                    string tmp=Path.Combine(Root,Guid.NewGuid().ToString("N"));
                    await System.Threading.Tasks.Task.Run(()=>ZipFile.ExtractToDirectory(zip,tmp));
                    Directory.Move(tmp,JavaDir);File.Delete(zip);
                }catch(Exception e){failure=e;}
                form.Close();
            };
            form.ShowDialog();
            if(failure!=null)throw failure;
        }
        return Java(JavaDir);
    }
    static string Resource(string name){
        using(var s=Assembly.GetExecutingAssembly().GetManifestResourceStream(name)){
            string digest=Hash(s);s.Position=0;
            string dest=Path.Combine(Root,digest.Substring(0,12)+"-"+name);
            if(File.Exists(dest))using(var old=File.OpenRead(dest)){if(Hash(old)==digest)return dest;}
            using(var output=File.Create(dest))s.CopyTo(output);
            return dest;
        }
    }
    [STAThread] static void Main(){
        try{
            Directory.CreateDirectory(Root);
            var exe=Prepare();
            if(exe==null)throw new Exception("Не найден модуль Java 21.");
            var cp=Resource("star.jar")+";"+Resource("json.jar");
            Process.Start(new ProcessStartInfo(exe,"-cp \""+cp+"\" star.Desktop"){UseShellExecute=false,WorkingDirectory=Root});
        }catch(Exception e){MessageBox.Show(e.Message,"STAR LAUNCHER",MessageBoxButtons.OK,MessageBoxIcon.Error);}
    }
}
