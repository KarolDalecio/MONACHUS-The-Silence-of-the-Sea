import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;


public final class Monachus extends JPanel {
    static final int COLS = 238, ROWS = 108, CW = 7, CH = 10;
    static final int W = COLS*CW, H = ROWS*CH, LEVELS=9, FPS=20;
    static final double DURATION=15.0;
    static final Color BG=new Color(3,5,9);
    static final String RAMP="    ....,,,:::;;;---===+++***ooOO##%%@@";
    static final Font FONT=new Font(Font.MONOSPACED,Font.PLAIN,11);
    enum Style { ASCII, PONTILHISMO, AREIA }
    private final byte[][][] maps=new byte[LEVELS][ROWS][COLS];
    private final byte[][][] backgrounds=new byte[LEVELS][ROWS][COLS];
    private final byte[][] monkMask=new byte[ROWS][COLS];
    private final BufferedImage[] glyphTiles=new BufferedImage[90];
    private static final int CLOUD=0, VORTEX=1, SEA=2, FOAM=3, SAND=4, MONK=5;
    private static final int PALETTES=6;
    private final BufferedImage[][] colorTiles=new BufferedImage[PALETTES][90];
    private static final Color[][] COLORS=makePalettes();
    private boolean colored=true;

    private double monkScale=0.74;
    private static final double MONK_X0=69.0, MONK_Y0=97.0;
    private static final double MONK_X1=69.0, MONK_Y1=95.0;
    private Style style=Style.ASCII;
    private boolean paused=false;
    private long started=System.nanoTime(), elapsedAtPause;
    private int captures=0;
    private JFrame window;

    Monachus() throws IOException {
        setOpaque(true);setBackground(BG);setFocusable(true);
        setPreferredSize(new Dimension(W,H));
        for (int k=0;k<LEVELS;k++){
            InputStream in=Monachus.class.getResourceAsStream("/level_"+k+".txt");
            if(in==null) throw new IOException("Mapa ausente: "+k);
            try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.US_ASCII))){
                for(int y=0;y<ROWS;y++){
                    String line=r.readLine();
                    if(line==null||line.length()!=COLS)throw new IOException("Mapa incompleto: "+k+"/"+y);
                    for(int x=0;x<COLS;x++){
                        int v=line.charAt(x)-33;
                        if(v<0||v>89)throw new IOException("Nivel incorreto: "+v);
                        maps[k][y][x]=(byte)v;
                    }
                }
            }
        }

        for(int k=0;k<LEVELS;k++){
            InputStream in=Monachus.class.getResourceAsStream("/background_"+k+".txt");
            if(in==null)throw new IOException("Background ausente: "+k);
            try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.US_ASCII))){
                for(int y=0;y<ROWS;y++){
                    String row=r.readLine();
                    if(row==null||row.length()!=COLS)throw new IOException("Background incompleto: "+k+"/"+y);
                    for(int x=0;x<COLS;x++)backgrounds[k][y][x]=(byte)(row.charAt(x)-33);
                }
            }
        }
        try(BufferedReader r=new BufferedReader(new InputStreamReader(
                Monachus.class.getResourceAsStream("/monk_mask.txt"),StandardCharsets.US_ASCII))){
            for(int y=0;y<ROWS;y++){
                String row=r.readLine();
                if(row==null||row.length()!=COLS)throw new IOException("Mascara incompleta "+y);
                for(int x=0;x<COLS;x++)monkMask[y][x]=(byte)(row.charAt(x)-33);
            }
        }
        initGlyphTiles();
        bind("1","style1",()->setStyle(Style.ASCII));
        bind("2","style2",()->setStyle(Style.PONTILHISMO));
        bind("3","style3",()->setStyle(Style.AREIA));
        bind("A","stylecycle",()->setStyle(Style.values()[(style.ordinal()+1)%3]));
        bind("C","toggleColor",()->{colored=!colored;updateTitle();repaint();});
        bind("Z","shrinkMonk",()->{monkScale=clamp(monkScale-0.05,0.60,0.96);updateTitle();repaint();});
        bind("X","growMonk",()->{monkScale=clamp(monkScale+0.05,0.60,0.96);updateTitle();repaint();});
        bind("SPACE","pause",()->{
            if(paused){started=System.nanoTime()-elapsedAtPause;paused=false;}
            else{elapsedAtPause=System.nanoTime()-started;paused=true;}
            repaint();
        });
        bind("R","restart",()->{started=System.nanoTime();paused=false;repaint();});
        bind("S","capture",()->{try{
            Path d=Path.of("captures");Files.createDirectories(d);
            Path f=d.resolve(String.format("monachus_%s_%s_%03d.png",style.name().toLowerCase(),colored?"color":"mono",++captures));
            ImageIO.write(render(time(),style),"png",f.toFile());
            System.out.println(f.toAbsolutePath());
        }catch(IOException ex){ex.printStackTrace();}});
        bind("ESCAPE","exit",()->System.exit(0));
    }
    static Color[][] makePalettes(){
        
        int[][] low={
            {30,51,119},    
            {44,104,148},  
            {4,72,98},
            {19,115,139},
            {98,61,55},
            {99,49,40}
        };
        int[][] high={
            {130,176,250},
            {187,233,255},
            {29,190,200},
            {178,250,238},
            {222,164,112},
            {247,166,93}
        };
        Color[][] pal=new Color[PALETTES][90];
        for(int zone=0;zone<PALETTES;zone++)for(int n=0;n<90;n++){
          
            double f=Math.pow(n/89.0,0.73);
            int r=(int)Math.round(low[zone][0]*(1-f)+high[zone][0]*f);
            int g=(int)Math.round(low[zone][1]*(1-f)+high[zone][1]*f);
            int b=(int)Math.round(low[zone][2]*(1-f)+high[zone][2]*f);
            pal[zone][n]=new Color(r,g,b);
        }
        return pal;
    }
    int paletteAt(int x,int y,double intensity,double phase,double t){

        if(monkCoverage(x,y,t)>=0.30) return MONK;
        if(y<70){

            if(phase>0.7 && x>=130 && x<=171 && y>=9 && intensity>=27) return VORTEX;
            return CLOUD;
        }
        if(y<95){
            if(intensity>48 || (phase>2 && x>=125 && x<=179 && y<77 && intensity>35)) return FOAM;
            return SEA;
        }
        return SAND;
    }
    void initGlyphTiles(){
        for(int n=0;n<glyphTiles.length;n++){
            int ix=(int)Math.round(n/89.0*(RAMP.length()-1));
            if(RAMP.charAt(ix)==' ')continue;
            BufferedImage b=new BufferedImage(CW,CH,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=b.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(FONT);g.setColor(gray(n));g.drawString(String.valueOf(RAMP.charAt(ix)),0,9);
            g.dispose();glyphTiles[n]=b;
            for(int z=0;z<PALETTES;z++){
                BufferedImage c=new BufferedImage(CW,CH,BufferedImage.TYPE_INT_ARGB);
                Graphics2D cg=c.createGraphics();
                cg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                cg.setFont(FONT);cg.setColor(COLORS[z][n]);
                cg.drawString(String.valueOf(RAMP.charAt(ix)),0,9);
                cg.dispose();colorTiles[z][n]=c;
            }
        }
    }
    void updateTitle(){if(window!=null)window.setTitle("MONACHUS — Silhueta proporcional | "+name(style)+" | "+(colored?"Cores":"Monocromático")+" | 1/2/3 estilos · Z/X tamanho · C cores");}
    void setStyle(Style s){style=s;updateTitle();repaint();}
    static String name(Style s){return switch(s){case ASCII->"ASCII";case PONTILHISMO->"Pontilhismo";case AREIA->"Grãos de areia";};}
    void bind(String key,String id,Runnable action){
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key),id);
        getActionMap().put(id,new AbstractAction(){public void actionPerformed(ActionEvent e){action.run();}});
    }
    static double clamp(double x,double min,double max){return Math.max(min,Math.min(max,x));}
    static double smooth(double t){t=clamp(t,0,1);return t*t*(3-2*t);}
    static double mix(double a,double b,double t){return a+(b-a)*t;}
    static double bell(double x,double center,double width){double u=(x-center)/width;return Math.exp(-u*u*0.5);}
    static double hash(int x,int y,int seed){
        long z=(x*374761393L+y*668265263L+seed*1442695040888963407L);
        z=(z^(z>>>13))*1274126177L;
        z=z^(z>>>16);
        return (z&0x7fffffff)/(double)0x7fffffff;
    }
    double time(){return(paused?elapsedAtPause:System.nanoTime()-started)/1e9;}

    static double stage(double sec){
        double t=((sec%DURATION)+DURATION)%DURATION;
        if(t<2) return 0;
        if(t<9.6)return 8*smooth((t-2)/7.6);
        if(t<12.1)return 8;
        return 8*(1-smooth((t-12.1)/2.9));
    }

    double level(int frame,double x,double y){
        x=clamp(x,0,COLS-1); y=clamp(y,0,ROWS-1);
        int x0=(int)x,y0=(int)y,x1=Math.min(COLS-1,x0+1),y1=Math.min(ROWS-1,y0+1);
        double a=x-x0,b=y-y0;
        return mix(mix(maps[frame][y0][x0]&255,maps[frame][y0][x1]&255,a),
                   mix(maps[frame][y1][x0]&255,maps[frame][y1][x1]&255,a),b);
    }
    double scene(double x,double y,double phase){
        int a=(int)phase,b=Math.min(8,a+1);
        return mix(level(a,x,y),level(b,x,y),phase-a);
    }
    double grid(byte[][] map,double x,double y){
        x=clamp(x,0,COLS-1);y=clamp(y,0,ROWS-1);
        int x0=(int)x,y0=(int)y,x1=Math.min(COLS-1,x0+1),y1=Math.min(ROWS-1,y0+1);
        double u=x-x0,v=y-y0;
        return mix(mix(map[y0][x0]&255,map[y0][x1]&255,u),
                   mix(map[y1][x0]&255,map[y1][x1]&255,u),v);
    }
    double background(double x,double y,double phase){
        int a=(int)phase,b=Math.min(8,a+1);
        return mix(grid(backgrounds[a],x,y),grid(backgrounds[b],x,y),phase-a);
    }

    double monkSourceX(double x){return MONK_X0+(x-MONK_X1)/monkScale;}
    double monkSourceY(double y){return MONK_Y0+(y-MONK_Y1)/monkScale;}

    
    double fabricDisplacement(double sx,double sy,double t){
        double edge=smooth((60.0-sx)/14.0);
        double low=smooth((sy-76.0)/10.0)*(1.0-smooth((sy-95.0)/4.0));
        return edge*low*0.62*Math.sin(t*2.7 + sy*0.12);
    }
    double monkCoverage(int x,int y,double t){
        double sx=monkSourceX(x), sy=monkSourceY(y);
        if(sx<36 || sx>80 || sy<45 || sy>101) return 0.0;
        sx+=fabricDisplacement(sx,sy,t);
        return clamp(grid(monkMask,sx,sy)/89.0,0,1);
    }
    double monkFigure(int x,int y,double t){
        double sx=monkSourceX(x), sy=monkSourceY(y);
        sx+=fabricDisplacement(sx,sy,t);
        return grid(maps[0],sx,sy);
    }

    
    double tone(int x,int y,double t,double phase){
        double strength=smooth(phase/8.0);
        double bx=x;
        if(y<70){
            double skyWeight=1.0-smooth((y-54.0)/16.0);
            bx+=(0.55+0.12*strength)*t*skyWeight;
        }
        if(y>=69 && y<96){
            double seaWeight=smooth((y-69.0)/6.0)*(1-smooth((y-88.0)/8.0));
            bx+=(0.32+0.16*strength)*t*seaWeight;
        }
        double v=background(bx,y,phase);
        double coverage=monkCoverage(x,y,t);
        if(coverage>0.001){
            double sx=monkSourceX(x), sy=monkSourceY(y);
            double center=monkFigure(x,y,t);
            double around=(grid(maps[0],sx-1.6,sy)+grid(maps[0],sx+1.6,sy)
                         +grid(maps[0],sx,sy-1.6)+grid(maps[0],sx,sy+1.6))*0.25;
           
            double figure=clamp(center+11.0*coverage+0.52*(center-around)*coverage,0,89);
            v=mix(v,figure,coverage);
        }
        return clamp(v,0,89);
    }
    static int shade(double v){return (int)clamp(68+v*1.99,0,248);}
    static Color gray(double v){int c=shade(v);return new Color(c,c,Math.min(255,c+2));}

    BufferedImage render(double sec,Style mode){
        BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();g.setColor(BG);g.fillRect(0,0,W,H);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(FONT);
        double t=(sec%DURATION+DURATION)%DURATION;
        double phase=stage(sec);
        String[] glyphs=new String[RAMP.length()];
        for(int k=0;k<glyphs.length;k++)glyphs[k]=String.valueOf(RAMP.charAt(k));
        Color[] lut=new Color[90];for(int k=0;k<90;k++)lut[k]=gray(k);
        for(int y=0;y<ROWS;y++){
            for(int x=0;x<COLS;x++){
                double v=tone(x,y,t,phase);
                int region=colored?paletteAt(x,y,v,phase,t):CLOUD;
                if(mode==Style.ASCII){
                    int level=(int)Math.round(v);
                    BufferedImage tile=colored?colorTiles[region][level]:glyphTiles[level];
                    if(tile!=null)g.drawImage(tile,x*CW,y*CH,null);
                } else if(mode==Style.PONTILHISMO){

                    double bright=clamp((v+8)/83.0,0,1);
                    double density=0.18+0.78*bright;
                    for(int n=0;n<7;n++){
                        if(hash(x,y,n+80)>density*(0.38+0.105*n))continue;
                        double dx=hash(x,y,n+101),dy=hash(x,y,n+120);
                        double size=0.7+2.3*bright + 0.3*hash(x,y,n+180);
                        int lev=(int)clamp(v*(0.66+0.5*hash(x,y,n+190)),0,89);
                        g.setColor(colored?COLORS[region][lev]:lut[lev]);
                        int px=(int)(x*CW+dx*CW),py=(int)(y*CH+dy*CH);
                        int d=Math.max(1,(int)Math.round(size));
                        g.fillOval(px,py,d,d);
                    }
                } else {

                    double density=0.19+0.77*clamp((v+8)/83.0,0,1);
                    for(int n=0;n<12;n++){
                        double h=hash(x,y,n+240);
                        if(h>density*0.89)continue;
                        double wind=(0.65+0.45*Math.sin(t*1.4+y*.16))*Math.sin(t*2.0+n*2.4);
                        int px=(int)(x*CW+hash(x,y,n+280)*CW+wind);
                        int py=(int)(y*CH+hash(x,y,n+300)*CH+0.6*Math.cos(t*2.1+n*1.7));
                        int shade=(int)clamp(11+v*(0.75+0.41*hash(x,y,n+320)),0,89);
                        g.setColor(colored?COLORS[region][shade]:lut[shade]);
                        g.fillRect(px,py,(h>0.8?2:1),1);
                    }
                }
            }
        }
        g.dispose();return img;
    }
    @Override protected void paintComponent(Graphics raw){
        super.paintComponent(raw);Graphics2D g=(Graphics2D)raw.create();
        double scale=Math.min((double)getWidth()/W,(double)getHeight()/H);
        g.translate((getWidth()-W*scale)/2,(getHeight()-H*scale)/2);g.scale(scale,scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(render(time(),style),0,0,null);g.dispose();
    }
    static Style parseStyle(String[] args){
        for(int i=0;i<args.length-1;i++)if(args[i].equals("--style")){
            return switch(args[i+1].toLowerCase()){
                case "ascii"->Style.ASCII;
                case "pontos","pontilhismo","dots"->Style.PONTILHISMO;
                case "areia","sand"->Style.AREIA;
                default->throw new IllegalArgumentException("Estilo: ascii | pontilhismo | areia");
            };
        }
        return Style.ASCII;
    }
    public static void main(String[] args)throws Exception{
        boolean export=Arrays.asList(args).contains("--preview")||Arrays.asList(args).contains("--frames");
        if(export)System.setProperty("java.awt.headless","true");
        Monachus app=new Monachus();Style mode=parseStyle(args);
        app.colored=!Arrays.asList(args).contains("--mono");
        if(args.length>0&&args[0].equals("--preview")){
            double t=args.length>1?Double.parseDouble(args[1]):0.5;
            Path dest=Path.of(args.length>2?args[2]:"preview.png");
            if(dest.getParent()!=null)Files.createDirectories(dest.getParent());
            ImageIO.write(app.render(t,mode),"png",dest.toFile());
            System.out.println(dest.toAbsolutePath());return;
        }
        if(args.length>0&&args[0].equals("--frames")){
            Path dir=Path.of(args.length>1?args[1]:"frames");Files.createDirectories(dir);
            double seconds=DURATION;
            for(int i=2;i<args.length-1;i++)if(args[i].equals("--seconds"))seconds=Double.parseDouble(args[i+1]);
            int count=(int)Math.ceil(FPS*seconds);
            for(int k=0;k<count;k++){
                ImageIO.write(app.render(k/(double)FPS,mode),"png",dir.resolve(String.format("frame_%04d.png",k)).toFile());
                if((k+1)%20==0)System.out.printf("%s: %d/%d%n",name(mode),k+1,count);
            }
            System.out.println("Quadros em "+dir.toAbsolutePath());return;
        }
        SwingUtilities.invokeLater(()->{
            JFrame win=new JFrame();app.window=win;
            win.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);win.setContentPane(app);
            Dimension screen=Toolkit.getDefaultToolkit().getScreenSize();
            win.setSize(Math.min(W,(int)(screen.width*0.92)),Math.min(H,(int)(screen.height*0.86)));
            win.setLocationRelativeTo(null);app.setStyle(mode);win.setVisible(true);
            new Timer(40,e->app.repaint()).start();app.requestFocusInWindow();
        });
    }
}
