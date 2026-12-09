#!/usr/bin/env python3
"""
Banking System — YOLO Document Image & Photo Recognition Trainer
Trains a YOLOv8 / YOLOv11 model to recognize, detect, and localize embedded images,
photos, ID portraits, signatures, and logos within document pages (KYC documents, forms, IDs).
"""

import os
import sys
import argparse
import logging
import yaml

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
logger = logging.getLogger("yolo-trainer")

DEFAULT_DATA_YAML_CONTENT = {
    "path": os.path.abspath("./dataset"),
    "train": "images/train",
    "val": "images/val",
    "names": {
        0: "document_photo",
        1: "signature",
        2: "logo",
        3: "document_stamp"
    }
}

def setup_dataset_structure(dataset_dir: str):
    """
    Creates standard YOLO dataset directory structure:
    dataset/
    ├── data.yaml
    ├── images/
    │   ├── train/
    │   └── val/
    └── labels/
        ├── train/
        └── val/
    """
    dirs = [
        os.path.join(dataset_dir, "images", "train"),
        os.path.join(dataset_dir, "images", "val"),
        os.path.join(dataset_dir, "labels", "train"),
        os.path.join(dataset_dir, "labels", "val")
    ]
    for d in dirs:
        os.makedirs(d, exist_ok=True)
        logger.info(f"Ensured directory exists: {d}")

    data_yaml_path = os.path.join(dataset_dir, "data.yaml")
    if not os.path.exists(data_yaml_path):
        config = DEFAULT_DATA_YAML_CONTENT.copy()
        config["path"] = os.path.abspath(dataset_dir)
        with open(data_yaml_path, "w") as f:
            yaml.dump(config, f, default_flow_style=False)
        logger.info(f"Created default dataset config: {data_yaml_path}")
    else:
        logger.info(f"Found existing data.yaml at {data_yaml_path}")

    return data_yaml_path

def train_yolo_model(data_yaml: str, base_model: str = "yolov8n.pt", epochs: int = 50, imgsz: int = 640, batch_size: int = 16, output_dir: str = "./runs"):
    """
    Trains a YOLO model using Ultralytics YOLOv8/v11 API.
    """
    try:
        from ultralytics import YOLO
    except ImportError:
        logger.error("Ultralytics library is missing. Install with: pip install ultralytics")
        sys.exit(1)

    logger.info(f"Loading base YOLO model: {base_model}")
    model = YOLO(base_model)

    logger.info(f"Starting YOLO training for {epochs} epochs on {data_yaml} (imgsz={imgsz}, batch={batch_size})...")
    results = model.train(
        data=data_yaml,
        epochs=epochs,
        imgsz=imgsz,
        batch=batch_size,
        project=output_dir,
        name="document_image_detector",
        exist_ok=True
    )

    best_weights = os.path.join(output_dir, "document_image_detector", "weights", "best.pt")
    if os.path.exists(best_weights):
        logger.info(f"Training complete! Best model saved to: {best_weights}")
        
        # Copy to ai-service directory as document_yolo_best.pt
        target_path = os.path.join(os.path.dirname(__file__), "document_yolo_best.pt")
        import shutil
        shutil.copy(best_weights, target_path)
        logger.info(f"Copied best weights for production microservice to: {target_path}")
        
        # Export to ONNX format for accelerated inference
        try:
            onnx_path = model.export(format="onnx")
            logger.info(f"Exported model to ONNX format: {onnx_path}")
        except Exception as e:
            logger.warning(f"Could not export model to ONNX: {e}")
    else:
        logger.warning(f"Training finished, but best weights not found at expected location: {best_weights}")

    return model

def main():
    parser = argparse.ArgumentParser(description="Train YOLO model for Document Image & Photo Extraction")
    parser.add_argument("--setup-dataset", action="store_true", help="Setup dataset folder structure and template data.yaml")
    parser.add_argument("--dataset-dir", type=str, default="./dataset", help="Path to dataset directory")
    parser.add_argument("--model", type=str, default="yolov8n.pt", help="Base model (yolov8n.pt, yolov8s.pt, yolo11n.pt)")
    parser.add_argument("--epochs", type=int, default=50, help="Number of training epochs")
    parser.add_argument("--imgsz", type=int, default=640, help="Image size for training")
    parser.add_argument("--batch", type=int, default=16, help="Batch size")

    args = parser.parse_args()

    if args.setup_dataset:
        yaml_path = setup_dataset_structure(args.dataset_dir)
        print(f"\n[+] Dataset structure prepared at: {args.dataset_dir}")
        print(f"Place your document images in: {os.path.join(args.dataset_dir, 'images', 'train')}")
        print(f"Place your YOLO label .txt files in: {os.path.join(args.dataset_dir, 'labels', 'train')}")
        print(f"Configure data.yaml at: {yaml_path}")
        print("Run training with: python train_yolo_document.py --dataset-dir ./dataset --epochs 50")
        return

    yaml_path = os.path.join(args.dataset_dir, "data.yaml")
    if not os.path.exists(yaml_path):
        logger.info(f"data.yaml not found. Setting up dataset structure at {args.dataset_dir}...")
        yaml_path = setup_dataset_structure(args.dataset_dir)

    train_yolo_model(
        data_yaml=yaml_path,
        base_model=args.model,
        epochs=args.epochs,
        imgsz=args.imgsz,
        batch_size=args.batch
    )

if __name__ == "__main__":
    main()
