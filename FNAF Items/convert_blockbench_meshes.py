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
for folder in (MESH, TEX, ANIM):
    folder.mkdir(parents=True, exist_ok=True)

SOURCES = {
    'alavanca': ('Alavanca.bbmodel', 'Alavanca.geo.json'),
    'porta': ('Porta.bbmodel', 'Porta.geo.json'),
    'lanterna': ('Lanterna.bbmodel', 'Lanterna.model.json'),
}

def write_textures(project, name):
    meta = []
    for i, tex in enumerate(project.get('textures', [])):
        target = TEX / (f'{name}_{i}.png' if name == 'lanterna' else f'{name}.png')
        src = tex.get('source', '')
        if not src.startswith('data:image/'):
            raise ValueError(f'Missing embedded texture for {name}: {i}')
        target.write_bytes(base64.b64decode(src.split(',', 1)[1]))
        meta.append({'file': target.name, 'width': tex.get('width', 16), 'height': tex.get('height', 16)})
    if not meta:
        raise ValueError(f'No embedded texture found for {name}')
    return meta

def rotate_point(point, pivot, rotation):
    x, y, z = [float(point[i]) - float(pivot[i]) for i in range(3)]
    rx, ry, rz = [math.radians(float(v)) for v in rotation]
    c, s = math.cos(rx), math.sin(rx)
    y, z = y*c - z*s, y*s + z*c
    c, s = math.cos(ry), math.sin(ry)
    x, z = x*c + z*s, -x*s + z*c
    c, s = math.cos(rz), math.sin(rz)
    x, y = x*c - y*s, x*s + y*c
    return [x + float(pivot[0]), y + float(pivot[1]), z + float(pivot[2])]

def append_box(meshes, name, bone, start, end, faces_uv, source_w, source_h, out_w, out_h, rotation=(0, 0, 0), pivot=None):
    x0, y0, z0 = [float(v) for v in start]
    x1, y1, z1 = [float(v) for v in end]
    lo = [min(x0, x1), min(y0, y1), min(z0, z1)]
    hi = [max(x0, x1), max(y0, y1), max(z0, z1)]
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    specs = {
        'north': [(x0,y1,z0),(x1,y1,z0),(x1,y0,z0),(x0,y0,z0)],
        'south': [(x1,y1,z1),(x0,y1,z1),(x0,y0,z1),(x1,y0,z1)],
        'east':  [(x1,y1,z0),(x1,y1,z1),(x1,y0,z1),(x1,y0,z0)],
        'west':  [(x0,y1,z1),(x0,y1,z0),(x0,y0,z0),(x0,y0,z1)],
        'up':    [(x0,y1,z1),(x1,y1,z1),(x1,y1,z0),(x0,y1,z0)],
        'down':  [(x0,y0,z0),(x1,y0,z0),(x1,y0,z1),(x0,y0,z1)],
    }
    vertices, face_list = {}, []
    for side, points in specs.items():
        uv = faces_uv.get(side)
        if not uv:
            continue
        u, v, du, dv = uv[:4]
        uv_points = [(u,v),(u+du,v),(u+du,v+dv),(u,v+dv)]
        uv_rotation = float(uv[4]) if len(uv) > 4 else 0.0
        if uv_rotation:
            angle = math.radians(uv_rotation)
            ca, sa = math.cos(angle), math.sin(angle)
            center_u, center_v = u + du/2.0, v + dv/2.0
            uv_points = [
                (center_u+(pu-center_u)*ca-(pv-center_v)*sa,
                 center_v+(pu-center_u)*sa+(pv-center_v)*ca)
                for pu, pv in uv_points
            ]
        ids, uv_map = [], {}
        for j, point in enumerate(points):
            if pivot is not None and any(abs(float(v)) > 1e-8 for v in rotation):
                point = rotate_point(point, pivot, rotation)
            vid = f'{side}_{j}_{len(meshes)}'
            vertices[vid] = point
            ids.append(vid)
            uv_map[vid] = [
                float(uv_points[j][0]) * out_w / source_w,
                float(uv_points[j][1]) * out_h / source_h
            ]
        face_list.append({'vertices': ids, 'uv': uv_map, 'texture': 0})
    if face_list:
        meshes.append({
            'name': name, 'uuid': f'mesh_{len(meshes)}', 'bone': bone,
            'origin': pivot or [0,0,0], 'vertices': vertices, 'faces': face_list
        })

def convert_bedrock(path, out_w, out_h):
    root = json.loads(path.read_text(encoding='utf-8'))
    geometry = root['minecraft:geometry'][0]
    desc = geometry.get('description', {})
    sw = float(desc.get('texture_width', out_w))
    sh = float(desc.get('texture_height', out_h))
    meshes = []
    for bone in geometry.get('bones', []):
        name = bone.get('name', '')
        if 'hitbox' in name.lower():
            continue
        for ci, cube in enumerate(bone.get('cubes', [])):
            origin, size = cube.get('origin'), cube.get('size')
            uv = cube.get('uv', {})
            if not origin or not size:
                continue
            end = [float(origin[i]) + float(size[i]) for i in range(3)]
            face_uv = {}
            if isinstance(uv, dict):
                for side, face in uv.items():
                    if 'uv' in face and 'uv_size' in face:
                        face_uv[side] = [
                            face['uv'][0], face['uv'][1],
                            face['uv_size'][0], face['uv_size'][1],
                            face.get('uv_rotation', 0)
                        ]
            rotation = cube.get('rotation', [0,0,0])
            pivot = cube.get('pivot', bone.get('pivot', [0,0,0]))
            append_box(meshes, f'{name}_{ci}', name, origin, end, face_uv,
                       sw, sh, out_w, out_h, rotation, pivot)
    return meshes, geometry

def convert_blockbench_json(path, out_w, out_h):
    root = json.loads(path.read_text(encoding='utf-8'))
    sw, sh = root.get('texture_size', [out_w, out_h])
    meshes = []
    for ei, element in enumerate(root.get('elements', [])):
        start, end = element.get('from'), element.get('to')
        faces = element.get('faces', {})
        if not start or not end:
            continue
        face_uv = {}
        for side, face in faces.items():
            uv = face.get('uv')
            if uv and len(uv) == 4:
                face_uv[side] = [
                    uv[0], uv[1], float(uv[2])-float(uv[0]),
                    float(uv[3])-float(uv[1]), face.get('rotation', 0)
                ]
        rotation = element.get('rotation', {})
        if 'angle' in rotation:
            axis = rotation.get('axis', 'y')
            values = [0,0,0]
            values['xyz'.index(axis)] = rotation['angle']
        else:
            values = [rotation.get('x',0), rotation.get('y',0), rotation.get('z',0)]
        pivot = rotation.get('origin', [
            (float(start[i])+float(end[i]))/2 for i in range(3)
        ])
        append_box(meshes, f'lanterna_{ei}', None, start, end, face_uv,
                   sw, sh, out_w, out_h, values, pivot)
    return meshes, root

def box_bounds(cube):
    origin, size = cube['origin'], cube['size']
    values = [[float(origin[i]), float(origin[i])+float(size[i])] for i in range(3)]
    return [min(values[i]) for i in range(3)] + [max(values[i]) for i in range(3)]

def minecraft_box(bounds):
    x0,y0,z0,x1,y1,z1 = bounds
    return [0.5+x0/16, y0/16, 0.5-z1/16, 0.5+x1/16, y1/16, 0.5-z0/16]

for name, (texture_project, model_file) in SOURCES.items():
    project = json.loads((SOURCE/texture_project).read_text(encoding='utf-8'))
    texture_meta = write_textures(project, name)
    if name in ('alavanca', 'porta'):
        meshes, geometry = convert_bedrock(
            SOURCE/model_file, texture_meta[0]['width'], texture_meta[0]['height']
        )
        bones = [
            {k:b[k] for k in ('name','parent','pivot','rotation') if k in b}
            for b in geometry.get('bones', [])
        ]
    else:
        meshes, model = convert_blockbench_json(
            SOURCE/model_file, texture_meta[0]['width'], texture_meta[0]['height']
        )
        bones = []
        display = model.get('display', {})
        if display:
            item_model_dir = OUT/'models/item'
            item_model_dir.mkdir(parents=True, exist_ok=True)
            item_model = {'parent':'minecraft:builtin/entity', 'display':display}
            (item_model_dir/'lanterna.json').write_text(
                json.dumps(item_model, separators=(',',':')), encoding='utf-8'
            )
    if not meshes:
        raise ValueError(f'No renderable cube geometry in {model_file}')
    output = {
        'format':'fnaf_custom_mesh_v1', 'model':name, 'texture':texture_meta,
        'bones':bones, 'outliner':[], 'meshes':meshes
    }
    (MESH/f'{name}.json').write_text(
        json.dumps(output, separators=(',',':')), encoding='utf-8'
    )

for name in ('Alavanca', 'Porta'):
    path = SOURCE/f'{name}.animation.json'
    if path.exists():
        (ANIM/f'{name.lower()}.json').write_text(
            path.read_text(encoding='utf-8'), encoding='utf-8'
        )

lever_geometry = json.loads((SOURCE/'Alavanca.geo.json').read_text(encoding='utf-8'))['minecraft:geometry'][0]
lever_hitbox = next(b for b in lever_geometry['bones'] if b.get('name','').lower() == 'hitbox')
lever_boxes = [minecraft_box(box_bounds(c)) for c in lever_hitbox.get('cubes', [])]
door_geometry = json.loads((SOURCE/'Porta.geo.json').read_text(encoding='utf-8'))['minecraft:geometry'][0]
door_bone = next(b for b in door_geometry['bones'] if b.get('name') == 'Porta')
door_boxes = [minecraft_box(box_bounds(c)) for c in door_bone.get('cubes', [])]

lines = [
    'package br.com.fnafitems;', '',
    'import net.minecraft.world.phys.shapes.Shapes;',
    'import net.minecraft.world.phys.shapes.VoxelShape;', '',
    '/** Generated collision shapes from the supplied Blockbench Hitbox/Porta geometry. */',
    'public final class FnafModelHitboxes {',
    '    private FnafModelHitboxes() {}'
]
for key, boxes in [('ALAVANCA', lever_boxes), ('PORTA', door_boxes)]:
    lines.append(f'    public static final VoxelShape {key} = combine(new double[][]{{')
    for box in boxes:
        lines.append('            {' + ', '.join(f'{v:.10f}D' for v in box) + '},')
    lines.append('    });')
lines += [
    '', '    private static VoxelShape combine(double[][] boxes) {',
    '        VoxelShape result = Shapes.empty();',
    '        for (double[] box : boxes) result = Shapes.or(result, Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]));',
    '        return result;', '    }', '}', ''
]
generated = ROOT/'src/main/java/br/com/fnafitems/FnafModelHitboxes.java'
generated.parent.mkdir(parents=True, exist_ok=True)
generated.write_text('\n'.join(lines), encoding='utf-8')

print('Converted supplied cuboid models without mesh simplification:')
for name in SOURCES:
    print(name, len(json.loads((MESH/f'{name}.json').read_text())['meshes']), 'mesh parts')
