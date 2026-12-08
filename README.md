# Northstar Home and Land Registry System

### Running locally

Python dependencies are managed using `requirements.txt`. The virtual environment (`.venv`) is intentionally excluded from version control.

After cloning the repository, create and activate a local virtual environment, then install the dependencies:

```bash
python3 -m venv .venv
source .venv/bin/activate
python -m pip install --upgrade pip
python -m pip install -r requirements.txt
python app.py
```

To add a new dependency:

```bash
python -m pip install package-name
python -m pip freeze > requirements.txt
```

Commit the updated `requirements.txt` so other developers can install the same dependencies.

Visit Swagger Documentation locally on:
```
http://localhost:8080/swagger-ui/index.html
```
