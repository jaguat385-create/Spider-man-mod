#!/usr/bin/env python3
"""Convert Blockbench Bedrock mesh projects stored in FNAF Items/ into runtime assets."""
import base64
import json
from pathlib import Path

ROOT = Path(".")
SOURCE = ROOT / "FNAF Items"
OUT = ROOT / "src/main/resources/assets/fnaf_items"
MESH = OUT / "meshes"
TEX = OUT / "textures/mesh"
ANIM = OUT / "animations"
for folder in (MESH, TEX, ANIM):
    folder.mkdir(parents=True, exist_ok=True)

MODELS = {
    "Alavanca": "alavanca",
    "Porta": "porta",
    "Lanterna": "lanterna",
}

def decode_texture(source, target):
    if not source or not source.startswith("data:image/"):
        raise ValueError(f"Texture source is not an embedded image: {target}")
    header, payload = source.split(",", 1)
    target.write_bytes(base64.b64decode(payload))

GEO_MODELS = {
    "Alavanca": ("alavanca", "Alavanca.geo.json"),
    "Porta": ("porta", "Porta.geo.json"),
    "Lanterna": ("lanterna", "Lanterna.geo.json"),
}

for source_name, (output_name, geo_filename) in GEO_MODELS.items():
    source_path = SOURCE / f"{source_name}.bbmodel"
    geo_path = SOURCE / geo_filename
    if not source_path.exists():
        raise FileNotFoundError(source_path)
    if not geo_path.exists():
        raise FileNotFoundError(geo_path)

    project = json.loads(source_path.read_text(encoding="utf-8"))
    bedrock = json.loads(geo_path.read_text(encoding="utf-8"))
    geometries = bedrock.get("minecraft:geometry", [])
    if not geometries:
        raise ValueError(f"No minecraft:geometry found in {geo_path}")
    geometry = geometries[0]
    description = geometry.get("description", {})

    texture_meta = []
    for index, texture in enumerate(project.get("textures", [])):
        target = TEX / (f"{output_name}_{index}.png" if output_name == "lanterna" else f"{output_name}.png")
        decode_texture(texture.get("source", ""), target)
        texture_meta.append({
            "file": target.name,
            "width": texture.get("width", 16),
            "height": texture.get("height", 16),
        })
    if not texture_meta:
        raise ValueError(f"No embedded textures found in {source_path}")

    meshes = []
    preserved_bones = []
    for bone in geometry.get("bones", []):
        preserved_bones.append({
            key: bone[key] for key in ("name", "parent", "pivot", "rotation", "mirror", "neverRender")
            if key in bone
        })
        poly_mesh = bone.get("poly_mesh")
        if not poly_mesh:
            continue

        positions = poly_mesh.get("positions", [])
        uvs = poly_mesh.get("uvs", [])
        normals = poly_mesh.get("normals", [])
        normalized_uvs = bool(poly_mesh.get("normalized_uvs", False))
        output_width = float(texture_meta[0]["width"])
        output_height = float(texture_meta[0]["height"])
        geo_width = float(description.get("texture_width", output_width))
        geo_height = float(description.get("texture_height", output_height))

        vertices = {}
        faces = []
        for poly in poly_mesh.get("polys", []):
            face_vertices = []
            face_uv = {}
            for corner in poly:
                if len(corner) < 3:
                    raise ValueError(f"Malformed polygon corner in {geo_path}, bone {bone.get('name')}")
                position_index, normal_index, uv_index = map(int, corner[:3])
                if not 0 <= position_index < len(positions):
                    raise ValueError(f"Invalid position index in {geo_path}, bone {bone.get('name')}")
                if not 0 <= uv_index < len(uvs):
                    raise ValueError(f"Invalid UV index in {geo_path}, bone {bone.get('name')}")
                if normals and not 0 <= normal_index < len(normals):
                    raise ValueError(f"Invalid normal index in {geo_path}, bone {bone.get('name')}")

                vertex_id = f"v{position_index}_uv{uv_index}"
                vertices[vertex_id] = positions[position_index]
                uv = uvs[uv_index]
                if normalized_uvs:
                    pixel_u = float(uv[0]) * geo_width
                    pixel_v = float(uv[1]) * geo_height
                else:
                    pixel_u = float(uv[0]) * output_width / geo_width
                    pixel_v = float(uv[1]) * output_height / geo_height
                face_vertices.append(vertex_id)
                face_uv[vertex_id] = [pixel_u, pixel_v]

            if len(face_vertices) >= 3:
                faces.append({"vertices": face_vertices, "uv": face_uv, "texture": 0})

        if not faces:
            continue
        meshes.append({
            "name": bone.get("name", "mesh"),
            "uuid": f"geo_{bone.get('name', 'mesh')}",
            "bone": bone.get("name"),
            "origin": bone.get("pivot", [0, 0, 0]),
            "vertices": vertices,
            "faces": faces,
        })

    if not meshes:
        raise ValueError(f"No polygon meshes found in {geo_path}")

    output = {
        "format": "fnaf_custom_mesh_v1",
        "model": output_name,
        "texture": texture_meta,
        "bones": preserved_bones,
        "outliner": project.get("outliner", []),
        "meshes": meshes,
    }
    (MESH / f"{output_name}.json").write_text(
        json.dumps(output, separators=(",", ":")), encoding="utf-8"
    )

for name in ("Alavanca", "Porta"):
    animation_path = SOURCE / f"{name}.animation.json"
    if animation_path.exists():
        target = ANIM / f"{name.lower()}.json"
        target.write_text(animation_path.read_text(encoding="utf-8"), encoding="utf-8")


def minecraft_box(element):
    start = element.get("from")
    end = element.get("to")
    if not start or not end:
        raise ValueError(f"Invalid bounding_box element in model: {element.get('name')}")
    xs = sorted((0.5 + float(start[0]) / 16.0, 0.5 + float(end[0]) / 16.0))
    ys = sorted((float(start[1]) / 16.0, float(end[1]) / 16.0))
    zs = sorted((0.5 - float(start[2]) / 16.0, 0.5 - float(end[2]) / 16.0))
    return [xs[0], ys[0], zs[0], xs[1], ys[1], zs[1]]


def minecraft_bone_box(geo_path, bone_name):
    bedrock = json.loads(geo_path.read_text(encoding="utf-8"))
    geometry = bedrock["minecraft:geometry"][0]
    bone = next((b for b in geometry.get("bones", []) if b.get("name") == bone_name), None)
    if bone is None or not bone.get("poly_mesh", {}).get("positions"):
        raise ValueError(f"Missing polygon mesh for collision bone {bone_name} in {geo_path}")
    positions = bone["poly_mesh"]["positions"]
    mins = [min(float(point[i]) for point in positions) for i in range(3)]
    maxs = [max(float(point[i]) for point in positions) for i in range(3)]
    xs = sorted((0.5 + mins[0] / 16.0, 0.5 + maxs[0] / 16.0))
    ys = sorted((mins[1] / 16.0, maxs[1] / 16.0))
    zs = sorted((0.5 - mins[2] / 16.0, 0.5 - maxs[2] / 16.0))
    return [xs[0], ys[0], zs[0], xs[1], ys[1], zs[1]]


lever_project = json.loads((SOURCE / "Alavanca.bbmodel").read_text(encoding="utf-8"))
lever_boxes = [
    minecraft_box(element)
    for element in lever_project.get("elements", [])
    if element.get("type") == "bounding_box" or element.get("name") == "bounding_box"
]
if not lever_boxes:
    raise ValueError("No bounding_box elements found in Alavanca.bbmodel")

hitboxes = {
    "ALAVANCA": lever_boxes,
    "PORTA": [minecraft_bone_box(SOURCE / "Porta.geo.json", "Porta")],
}

java_lines = [
    "package br.com.fnafitems;",
    "",
    "import net.minecraft.world.phys.shapes.Shapes;",
    "import net.minecraft.world.phys.shapes.VoxelShape;",
    "",
    "/** Generated collision-only shapes: lever bounding_box and the movable door bone mesh. */",
    "public final class FnafModelHitboxes {",
    "    private FnafModelHitboxes() {}",
]
for key, boxes in hitboxes.items():
    java_lines.append(f"    public static final VoxelShape {key} = combine(new double[][]{{")
    for box in boxes:
        java_lines.append("            {" + ", ".join(f"{value:.10f}D" for value in box) + "},")
    java_lines.append("    });")
java_lines += [
    "",
    "    private static VoxelShape combine(double[][] boxes) {",
    "        VoxelShape result = Shapes.empty();",
    "        for (double[] box : boxes) {",
    "            result = Shapes.or(result, Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]));",
    "        }",
    "        return result;",
    "    }",
    "}",
    "",
]
generated = ROOT / "src/main/java/br/com/fnafitems/FnafModelHitboxes.java"
generated.parent.mkdir(parents=True, exist_ok=True)
generated.write_text("\n".join(java_lines), encoding="utf-8")

print("Converted Blockbench mesh assets:")
for name in MODELS.values():
    print(f" - {name}: {MESH / (name + '.json')}")
