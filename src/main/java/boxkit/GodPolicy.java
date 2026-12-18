package boxkit;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

record GodPolicy(boolean enabled,boolean allowHost,boolean allowCreative,int opLevel) {
    static final GodPolicy OFF=new GodPolicy(false,false,false,4);

    boolean permits(boolean host,boolean creative,boolean operator){
        return enabled && ((allowHost && host) || (allowCreative && creative) || operator);
    }

    private static boolean flag(Properties p,String key){
        return switch(p.getProperty(key,"").trim()){
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException(key);
        };
    }

    static GodPolicy read(Path path){
        try {
            if(Files.notExists(path)) Files.writeString(path,"""
                # BoxKit 1.3.0 - restart the server or reopen the local world after editing.
                # Set enabled=false to disable God mode for everyone.
                enabled=true
                allowHost=true
                allowCreative=false
                opLevel=2
                """,StandardOpenOption.CREATE_NEW);
            Properties p=new Properties();
            try(var in=Files.newBufferedReader(path)){p.load(in);}
            int level=Integer.parseInt(p.getProperty("opLevel","").trim());
            if(level<1 || level>4) throw new IllegalArgumentException("opLevel");
            return new GodPolicy(flag(p,"enabled"),flag(p,"allowHost"),flag(p,"allowCreative"),level);
        } catch(IOException | IllegalArgumentException e){
            System.err.println("BoxKit: God mode disabled. Check "+path+" ("+e+")");
            return OFF;
        }
    }
}
