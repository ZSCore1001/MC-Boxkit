package boxkit;
import java.nio.file.Files;

public class PolicyTest {
    public static void main(String[] args) throws Exception {
        var dir=Files.createTempDirectory("boxkit-check");
        var file=dir.resolve("test.properties");
        try{
            var p=GodPolicy.read(file);
            assert p.opLevel()==2 && p.permits(true,false,false);
            assert !p.permits(false,true,false) && p.permits(false,false,true);
            assert !p.permits(false,false,false);
            String defaults=Files.readString(file);
            Files.writeString(file,defaults.replace("enabled=true","enabled=false"));
            assert !GodPolicy.read(file).permits(true,true,true);
            Files.writeString(file,defaults.replace("allowCreative=false","allowCreative=true").replace("allowHost=true","allowHost=false").replace("opLevel=2","opLevel=4"));
            var custom=GodPolicy.read(file);
            assert custom.opLevel()==4 && custom.permits(false,true,false);
            assert !custom.permits(true,false,false);
            Files.writeString(file,defaults.replace("opLevel=2","opLevel=0"));
            assert !GodPolicy.read(file).permits(true,true,true);
            Files.writeString(file,"enabled=true");
            assert !GodPolicy.read(file).permits(true,true,true);
            System.out.println("Policy checks passed");
        } finally {Files.deleteIfExists(file);Files.deleteIfExists(dir);}
    }
}
