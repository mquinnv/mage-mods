import re,subprocess
T='tex2'
def pixels(path, size=None):
    args=['magick',path]
    if size: args+=['-crop',f'{size}x{size}+0+0','+repage']
    out=subprocess.run(args+['txt:-'],capture_output=True,text=True).stdout
    g={}
    for l in out.splitlines()[1:]:
        m=re.match(r'(\d+),(\d+):.*#([0-9A-Fa-f]{6,8})',l)
        h=m[3]; a=int(h[6:8],16) if len(h)==8 else 255
        g[(int(m[2]),int(m[1]))]=(tuple(int(h[i:i+2],16) for i in (0,2,4)),a)
    return g
def sprite(name):
    return {k:v[0] for k,v in pixels(f'{T}/item/{name}.png').items() if v[1]>128}
