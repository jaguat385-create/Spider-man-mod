#!/usr/bin/env python3
"""Convert Blockbench Bedrock mesh projects into runtime mesh data for the Fabric renderer."""
import base64
import json
from pathlib import Path

ROOT = Path(".")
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
    data = base64.b64decode(payload)
    target.write_bytes(data)

for source_name, output_name in MODELS.items():
    source_path = ROOT / f"{source_name}.bbmodel"
    if not source_path.exists():
        raise FileNotFoundError(source_path)
    project = json.loads(source_path.read_text(encoding="utf-8"))
    bone_for_element = {}
    def map_bones(nodes, current_bone=None):
        for node in nodes or []:
            if isinstance(node, str):
                bone_for_element[node] = current_bone
            else:
                next_bone = node.get("name", current_bone)
                map_bones(node.get("children", []), next_bone)
    map_bones(project.get("outliner", []))
    meshes = []
    for element in project.get("elements", []):
        if element.get("type") != "mesh" or element.get("export") is False or element.get("visibility") is False:
            continue
        meshes.append({
            "name": element.get("name", "mesh"),
            "uuid": element.get("uuid", ""),
            "bone": bone_for_element.get(element.get("uuid", "")),
            "origin": element.get("origin", [0, 0, 0]),
            "vertices": element.get("vertices", {}),
            "faces": [
                {"vertices": face.get("vertices", []), "uv": face.get("uv", {}), "texture": face.get("texture", 0)}
                for face in element.get("faces", {}).values()
            ],
        })
    if not meshes:
        raise ValueError(f"No exported mesh elements in {source_path}")
    texture_meta = []
    for index, texture in enumerate(project.get("textures", [])):
        target = TEX / (f"{output_name}_{index}.png" if output_name == "lanterna" else f"{output_name}.png")
        decode_texture(texture.get("source", ""), target)
        texture_meta.append({"file": target.name, "width": texture.get("width", 16), "height": texture.get("height", 16)})
    output = {
        "format": "fnaf_custom_mesh_v1",
        "model": output_name,
        "texture": texture_meta,
        "outliner": project.get("outliner", []),
        "meshes": meshes,
    }
    (MESH / f"{output_name}.json").write_text(json.dumps(output, separators=(",", ":")), encoding="utf-8")

for name in ("Alavanca", "Porta"):
    animation_path = ROOT / f"{name}.animation.json"
    if animation_path.exists():
        target = ANIM / f"{name.lower()}.json"
        target.write_text(animation_path.read_text(encoding="utf-8"), encoding="utf-8")


# Collision boxes are metadata only: never include them in the rendered mesh.
# Generate Minecraft VoxelShapes from Blockbench bounding_box elements so the
# collision always follows the model file without drawing these helper boxes.
def minecraft_box(element):
    start = element.get("from")
    end = element.get("to")
    if not start or not end:
        raise ValueError(f"Invalid bounding_box element in model: {element.get('name')}")
    # Match FnafMeshBlockRenderer: X is centered at 0.5, Y starts at block
    # origin, and Z is mirrored around 0.5.
    xs = sorted((0.5 + float(start[0]) / 16.0, 0.5 + float(end[0]) / 16.0))
    ys = sorted((float(start[1]) / 16.0, float(end[1]) / 16.0))
    zs = sorted((0.5 - float(start[2]) / 16.0, 0.5 - float(end[2]) / 16.0))
    return [xs[0], ys[0], zs[0], xs[1], ys[1], zs[1]]

hitboxes = {}
for source_name, output_name in (("Alavanca", "ALAVANCA"), ("Porta", "PORTA")):
    project = json.loads((ROOT / f"{source_name}.bbmodel").read_text(encoding="utf-8"))
    boxes = [
        minecraft_box(element)
        for element in project.get("elements", [])
        if element.get("type") == "bounding_box" or element.get("name") == "bounding_box"
    ]
    if not boxes:
        raise ValueError(f"No bounding_box elements found in {source_name}.bbmodel")
    hitboxes[output_name] = boxes

java_lines = [
    "package br.com.fnafitems;",
    "",
    "import net.minecraft.world.phys.shapes.Shapes;",
    "import net.minecraft.world.phys.shapes.VoxelShape;",
    "",
    "/** Generated from Blockbench bounding_box elements. These boxes are collision-only metadata. */",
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
generated.write_text("\\n".join(java_lines), encoding="utf-8")

print("Converted Blockbench mesh assets:")
for name in MODELS.values():
    print(f" - {name}: {MESH / (name + '.json')}")
