#!/usr/bin/env python3
"""Convert the supplied Blockbench/Bedrock models without simplifying their geometry."""
import base64, json, math
from pathlib import Path

ROOT = Path('.')
SOURCE = ROOT / 'FNAF Items'
OUT = ROOT / 'src/main/resources/assets/fnaf_items'
MESH = OUT / 'meshes'
TEX = OUT / 'textures/mesh'
ANIM = OUT / 'animations'
for folder in (MESH, TEX, ANIM): folder.mkdir(parents=True, exist_ok=True)

SOURCES = {
    'alavanca': ('Alavanca.bbmodel', 'Alavanca.geo.json'),
    'porta': ('Porta.bbmodel', 'Porta.geo.json'),
    'lanterna': ('Lanterna.bbmodel', 'Lanterna.model.json'),
}

def write_textures(project, name):
    meta=[]
    for i, tex in enumerate(project.get('textures', [])):
        target=TEX/(f'{name}_{i}.png' if name=='lanterna' else f'{name}.png')
        src=tex.get('source','')
        if not src.startswith('data:image/'):
            raise ValueError(f'Missing embedded texture for {name}: {i}')
        target.write_bytes(base64.b64decode(src.split(',',1)[1]))
        meta.append({'file':target.name,'width':tex.get('width',16),'height':tex.get('height',16)})
    if not meta: raise ValueError(f'No embedded texture found for {name}')
    return meta

def rotate_point(p, pivot, rotation):
    x,y,z=[float(p[i])-float(pivot[i]) for i in range(3)]
    rx,ry,rz=[math.radians(float(v)) for v in rotation]
    # Blockbench Euler order: X, then Y, then Z.
    cy,sy=math.cos(rx),math.sin(rx); y,z=y*cy-z*sy,y*sy+z*cy
    cy,sy=math.cos(ry),math.sin(ry); x,z=x*cy+z*sy,-x*sy+z*cy
    cy,sy=math.cos(rz),math.sin(rz); x,y=x*cy-y*sy,x*sy+y*cy
    return [x+float(pivot[0]),y+float(pivot[1]),z+float(pivot[2])]

def append_box(meshes, name, bone, start, end, faces_uv, source_w, source_h, out_w, out_h, rotation=(0,0,0), pivot=None):
    x0,y0,z0=[float(v) for v in start]; x1,y1,z1=[float(v) for v in end]
    lo=[min(x0,x1),min(y0,y1),min(z0,z1)]; hi=[max(x0,x1),max(y0,y1),max(z0,z1)]
    x0,y0,z0=lo; x1,y1,z1=hi
    # Face vertices wind outward. Bedrock and Blockbench use the same named face planes.
    specs={
      'north':([(x0,y1,z0),(x1,y1,z0),(x1,y0,z0),(x0,y0,z0)]),
      'south':([(x1,y1,z1),(x0,y1,z1),(x0,y0,z1),(x1,y0,z1)]),
      'east': ([(x1,y1,z0),(x1,y1,z1),(x1,y0,z1),(x1,y0,z0)]),
      'west': ([(x0,y1,z1),(x0,y1,z0),(x0,y0,z0),(x0,y0,z1)]),
      'up':   ([(x0,y1,z1),(x1,y1,z1),(x1,y1,z0),(x0,y1,z0)]),
      'down': ([(x0,y0,z0),(x1,y0,z0),(x1,y0,z1),(x0,y0,z1)]),
    }
    vertices={}; face_list=[]
    for side, points in specs.items():
        uv=faces_uv.get(side)
        if not uv: continue
        u,v,du,dv=uv[:4]
        uv_points=[(u,v),(u+du,v),(u+du,v+dv),(u,v+dv)]
        uv_rotation=float(uv[4]) if len(uv)>4 else 0.0
        if uv_rotation:
            angle=math.radians(uv_rotation); ca,sa=math.cos(angle),math.sin(angle)
            center_u=u+du/2.0; center_v=v+dv/2.0
            uv_points=[(center_u+(pu-center_u)*ca-(pv-center_v)*sa, center_v+(pu-center_u)*sa+(pv-center_v)*ca) for pu,pv in uv_points]
        ids=[]; uv_map={}
        for j,point in enumerate(points):
            if pivot is not None and any(abs(float(v))>1e-8 for v in rotation): point=rotate_point(point,pivot,rotation)
            vid=f'{side}_{j}_{len(meshes)}'
            vertices[vid]=point
            ids.append(vid)
            uv_map[vid]=[float(uv_points[j][0])*out_w/source_w,float(uv_points[j][1])*out_h/source_h]
        face_list.append({'vertices':ids,'uv':uv_map,'texture':0})
    if face_list: meshes.append({'name':name,'uuid':f'mesh_{len(meshes)}','bone':bone,'origin':pivot or [0,0,0],'vertices':vertices,'faces':face_list})

def convert_bedrock(path, out_w, out_h):
    root=json.loads(path.read_text(encoding='utf-8'))
    geometry=root['minecraft:geometry'][0]
    desc=geometry.get('description',{})
    sw=float(desc.get('texture_width',out_w)); sh=float(desc.get('texture_height',out_h))
    meshes=[]
    for bone in geometry.get('bones',[]):
        name=bone.get('name','')
        if 'hitbox' in name.lower(): continue
        for ci,cube in enumerate(bone.get('cubes',[])):
            origin=cube.get('origin'); size=cube.get('size'); uv=cube.get('uv',{})
            if not origin or not size: continue
            end=[float(origin[i])+float(size[i]) for i in range(3)]
            face_uv={}
            if isinstance(uv,dict):
                for side,face in uv.items():
                    if 'uv' in face and 'uv_size' in face:
                        face_uv[side]=[face['uv'][0],face['uv'][1],face['uv_size'][0],face['uv_size'][1],face.get('uv_rotation',0)]
            rot=cube.get('rotation',[0,0,0]); pivot=cube.get('pivot',bone.get('pivot',[0,0,0]))
            append_box(meshes,f'{name}_{ci}',name,origin,end,face_uv,sw,sh,out_w,out_h,rot,pivot)
    return meshes,geometry

def convert_blockbench_json(path, out_w, out_h):
    root=json.loads(path.read_text(encoding='utf-8'))
    sw,sh=root.get('texture_size',[out_w,[Ý]ÚJNÈY\Ú\ÏV×BÜZK[[Y[[[[Y\]JÛÝÙ]
	Ù[[Y[ÉË×JJNÝ\Y[[Y[Ù]
	ÙÛIÊNÈ[Y[[Y[Ù]
	ÝÉÊNÈXÙ\ÏY[[Y[Ù]
	ÙXÙ\ÉËßJBYÝÝ\ÜÝ[ÛÛ[YBXÙWÝ]^ßBÜÚYKXÙH[XÙ\Ë][\Ê
N]YXÙKÙ]
	Ý]ÊBY][[]OOMXÙWÝ]ÜÚYWOVÝ]ÌK]ÌWKØ]
]ÌJKYØ]
]ÌJKØ]
]Ì×JKYØ]
]ÌWKXÙKÙ]
	ÜÝ][ÛË
WBÝ][ÛY[[Y[Ù]
	ÜÝ][ÛËßJBY	Ø[ÛIÈ[Ý][Û^\Ï\Ý][ÛÙ]
	Ø^\ÉË	ÞIÊNÈVÌNÈÉÞ^Ë[^
^\ÊWO\Ý][ÛÉØ[ÛI×B[ÙNVÜÝ][ÛÙ]
	Þ	Ë
KÝ][ÛÙ]
	ÞIË
KÝ][ÛÙ]
	ÞË
WB]Ý\Ý][ÛÙ]
	ÛÜYÚ[ËÊØ]
Ý\ÚWJJÙØ]
[ÚWJJKÌÜH[[ÙJÊWJB\[ØÞ
Y\Ú\ËÛ[\WÞÙZ_IËÛKÝ\[XÙWÝ]ÝËÚÝ]ÝËÝ]Ú]Ý
B]\Y\Ú\ËÛÝYÞØÝ[ÊÝXJNÏXÝXVÉÛÜYÚ[×NÈÏXÝXVÉÜÚ^I×B[ÏVÖÙØ]
ÖÚWJKØ]
ÖÚWJJÙØ]
ÖÚWJWHÜH[[ÙJÊWB]\ÛZ[[ÖÚWJHÜH[[ÙJÊWJÖÛX^
[ÖÚWJHÜH[[ÙJÊWBYX×ØÞ
Ý[ÊNLKLKOXÝ[Â]\ÌJÞÌMLÌMK^KÌMJÞKÌMLKÌMK^ÌMBÜ[YK
^\WÜÚXÝ[Ù[Ù[JH[ÓÕTÑTË][\Ê
NÚXÝZÛÛØYÊ
ÓÕTÑKÝ^\WÜÚXÝ
KXYÝ^
[ÛÙ[ÏIÝ]N	ÊJB^\WÛY]O]Ü]WÝ^\\ÊÚXÝ[YJBY[YH[
	Ø[][ØIË	ÜÜIÊNY\Ú\ËÙ[ÛY]OXÛÛ\ØYØÚÊÓÕTÑKÛ[Ù[Ù[K^\WÛY]VÌVÉÝÚY	×K^\WÛY]VÌVÉÚZYÚ	×JBÛ\ÏVÞÚÎÚ×HÜÈ[
	Û[YIË	Ü\[	Ë	Ü]Ý	Ë	ÜÝ][ÛÊHYÈ[HÜ[Ù[ÛY]KÙ]
	ØÛ\ÉË×JWB[ÙNY\Ú\Ë[Ù[XÛÛ\ØØÚØ[ÚÚÛÛÓÕTÑKÛ[Ù[Ù[K^\WÛY]VÌVÉÝÚY	×K^\WÛY]VÌVÉÚZYÚ	×JBÛ\ÏV×BYÝY\Ú\ÎZ\ÙH[YQ\ÜÓÈ[\XHÝXHÙ[ÛY]H[Û[Ù[Ù[_IÊBÝ]]^ÉÙÜX]	ÎÙYØÝ\ÝÛWÛY\ÚÝIË	Û[Ù[	Î[YK	Ý^\IÎ^\WÛY]K	ØÛ\ÉÎÛ\Ë	ÛÝ][\Î×K	ÛY\Ú\ÉÎY\Ú\ßB
QTÒÙÞÛ[Y_KÛÛÊKÜ]WÝ^
ÛÛ[\ÊÝ]]Ù\\]ÜÏJ	Ë	Ë	ÎÊJK[ÛÙ[ÏIÝ]N	ÊBÜ[YH[
	Ð[][ØIË	ÔÜIÊNTÓÕTÑKÙÞÛ[Y_K[[X][ÛÛÛÂY^\ÝÊ
N
SSKÙÞÛ[YKÝÙ\
_KÛÛÊKÜ]WÝ^
XYÝ^
[ÛÙ[ÏIÝ]N	ÊK[ÛÙ[ÏIÝ]N	ÊB]\ÙÙ[ÏZÛÛØYÊ
ÓÕTÑKÉÐ[][ØKÙ[ËÛÛÊKXYÝ^
[ÛÙ[ÏIÝ]N	ÊJVÉÛZ[XÜYÙ[ÛY]I×VÌB]\Ú][^
Ü[]\ÙÙ[ÖÉØÛ\É×HYÙ]
	Û[YIË	ÉÊKÝÙ\
OOIÚ]Þ	ÊB]\ØÞ\ÏVÛX×ØÞ
ÞØÝ[ÊÊJHÜÈ[]\Ú]Ù]
	ØÝX\ÉË×JWBÛÜÙÙ[ÏZÛÛØYÊ
ÓÕTÑKÉÔÜKÙ[ËÛÛÊKXYÝ^
[ÛÙ[ÏIÝ]N	ÊJVÉÛZ[XÜYÙ[ÛY]I×VÌBÛÜØÛO[^
Ü[ÛÜÙÙ[ÖÉØÛ\É×HYÙ]
	Û[YIÊOOIÔÜIÊBÛÜØÞ\ÏVÛX×ØÞ
ÞØÝ[ÊÊJHÜÈ[ÛÜØÛKÙ]
	ØÝX\ÉË×JWB[\ÏVÉÜXÚØYÙHÛÛKY][\ÎÉË	ÉË	Ú[\Ü]Z[XÜYÛÜ\ËÚ\\ËÚ\\ÎÉË	Ú[\Ü]Z[XÜYÛÜ\ËÚ\\ËÞ[Ú\NÉË	ÉË	ËÊÙ[\]YÛÛ\Ú[ÛÚ\\ÈÛHHÝ\YYØÚØ[Ú]ÞÔÜHÙ[ÛY]K
ÉË	ÜXXÈ[[Û\ÜÈY[Ù[]Þ\ÈÉË	È]]HY[Ù[]Þ\Ê
HßI×BÜÙ^KÞ\È[Ê	ÐSUSÐIË]\ØÞ\ÊK
	ÔÔIËÛÜØÞ\ÊWN[\Ë\[
ÈXXÈÝ]XÈ[[Þ[Ú\HÚÙ^_HHÛÛX[J]ÈÝXV×V×^ÞÉÊBÜÞ[Þ\Î[\Ë\[
	ÈÉÊÉË	ËÚ[ÞÝLQ	ÈÜ[Þ
JÉßK	ÊB[\Ë\[
	ÈJNÉÊB[\È
ÏHÉÉË	È]]HÝ]XÈÞ[Ú\HÛÛX[JÝXV×V×HÞ\ÊHÉË	ÈÞ[Ú\H\Ý[HÚ\\Ë[\J
NÉË	ÈÜ
ÝXV×HÞÞ\ÊH\Ý[HÚ\\ËÜ\Ý[Ú\\ËÞ
ÞÌKÞÌWKÞÌKÞÌ×KÞÍKÞÍWJJNÉË	È]\\Ý[ÉË	ÈIË	ßIË	É×BÙ[TÓÕÉÜÜËÛXZ[Ú]KØØÛÛKÙY][\ËÑY[Ù[]Þ\Ë]IÎÈÙ[\[ZÙ\\[ÏUYK^\ÝÛÚÏUYJNÈÙ[Ü]WÝ^
	×ËÚ[[\ÊK[ÛÙ[ÏIÝ]N	ÊB[
	ÐÛÛ\YÝ\YYÝXÚY[Ù[ÈÚ]Ý]Y\ÚÚ[\YXØ][ÛÊBÜ[YH[ÓÕTÑTÎ[
[YK[ÛÛØYÊ
QTÒÙÞÛ[Y_KÛÛÊKXYÝ^

JVÉÛY\Ú\É×JK	ÛY\Ú\ÉÊB