
from flask import Flask, render_template, request, redirect, url_for
from datetime import datetime, timezone
from statuses import (
    is_valid_transition, 
    ALLOWED_TRANSITIONS
    )

app = Flask(__name__)

application_list = [
    {
        "reference": "APP-001",
        "applicant": "Alice Brown",
        "status": "SUBMITTED",
        "assigned_caseworker_id": None
    },
    {
        "reference": "APP-002",
        "applicant": "James Smith",
        "status": "SUBMITTED",
        "assigned_caseworker_id": None
    }
]

caseworker_list = [
    {
        "id": 1,
        "name": "Sarah Jones"
    },
    {
        "id": 2,
        "name": "David Wilson"
    },
    {
        "id": 3,
        "name": "Emma Taylor"
    }
]

application_history = []

@app.route("/")
def home():
    return render_template("index.html")


@app.route("/applications")
def applications():

    search_query = request.args.get("search", "").strip()
    status_filter = request.args.get("status", "").strip()

    filtered_applications = application_list

    # Filter by reference or applicant name
    if search_query:
        filtered_applications = [
            application
            for application in filtered_applications
            if search_query.lower() in application["reference"].lower()
            or search_query.lower() in application["applicant"].lower()
        ]

    # Filter by status
    if status_filter:
        filtered_applications = [
            application
            for application in filtered_applications
            if application["status"] == status_filter
        ]

    return render_template(
        "applications.html",
        applications=filtered_applications,
        search_query=search_query,
        status_filter=status_filter
    )

@app.route("/applications/<reference>")
def application_detail(reference):

    application = next(
        (
            application
            for application in application_list
            if application["reference"] == reference
        ),
        None
    )

    if application is None:
        return "Application not found", 404

    return render_template(
    "application_detail.html",
    application=application,
    allowed_transitions=ALLOWED_TRANSITIONS.get(
        # .get() is given a default value of []
        application["status"],
        []
    ),
    caseworkers=caseworker_list
)


@app.route(
    "/applications/<reference>/status",
    methods=["POST"]
)
def update_application_status(reference):

    application = next(
        (
            application
            for application in application_list
            if application["reference"] == reference
        ),
        None
    )

    if application is None:
        return "Application not found", 404

    new_status = request.form.get("status", "").strip()

    previous_status = application["status"]

    if not is_valid_transition(previous_status, new_status):
        return "Invalid status transition", 400

    application["status"] = new_status

    application_history.append({
        "reference": reference,
        "event_type": "STATUS_CHANGED",
        "previous_status": previous_status,
        "new_status": new_status,
        "description": f"Status changed from {previous_status} to {new_status}",
        "timestamp": datetime.now(timezone.utc)
    })

    return redirect(
        url_for(
            "application_detail",
            reference=reference
        )
    )

@app.route("/applications/new", methods=["GET", "POST"])
def create_application():

    error = None

    if request.method == "POST":

        reference = request.form.get("reference", "").strip()
        applicant = request.form.get("applicant", "").strip()

        if not reference:
            error = "Application reference is required."

        elif not applicant:
            error = "Applicant name is required."

        elif any(
            application["reference"] == reference
            for application in application_list
        ):
            error = "That application reference already exists."

        if error is None:

            new_application = {
                "reference": reference,
                "applicant": applicant,
                "status": "SUBMITTED",
                "assigned_caseworker_id": None
            }

            application_list.append(new_application)
            application_history.append({
                "reference": reference,
                "event_type": "CREATED",
                "previous_status": None,
                "new_status": "SUBMITTED",
                "description": "Application received",
                "timestamp": datetime.now(timezone.utc)
            })

            return redirect(url_for("applications"))

    return render_template(
        "create_application.html",
        error=error
    )

@app.route("/applications/<reference>/history")
def application_history_page(reference):

    application = next(
        (
            application
            for application in application_list
            if application["reference"] == reference
        ),
        None
    )

    if application is None:
        return "Application not found", 404

    history = [
        event
        for event in application_history
        if event["reference"] == reference
    ]

    history = sorted(
        history,
        key=lambda event: event["timestamp"],
        reverse=True
    )

    return render_template(
        "application_history.html",
        application=application,
        history=history
    )

@app.route(
    "/applications/<reference>/assignment",
    methods=["POST"]
)
def assign_application(reference):

    application = next(
        (
            application
            for application in application_list
            if application["reference"] == reference
        ),
        None
    )

    if application is None:
        return "Application not found", 404

    caseworker_id = request.form.get("caseworker_id", "").strip()

    caseworker = next(
        (
            caseworker
            for caseworker in caseworker_list
            if str(caseworker["id"]) == caseworker_id
        ),
        None
    )

    if caseworker is None:
        return "Invalid caseworker", 400

    previous_caseworker_id = application["assigned_caseworker_id"]
    previous_status = application["status"]

    if previous_caseworker_id == caseworker["id"]:
        return redirect(
            url_for("application_detail", reference=reference)
        )

    application["assigned_caseworker_id"] = caseworker["id"]

    # First assignment moves SUBMITTED applications to ASSIGNED
    if previous_caseworker_id is None and previous_status == "SUBMITTED":
        application["status"] = "ASSIGNED"

    new_status = application["status"]

    if previous_caseworker_id is None:
        event_type = "ASSIGNED"
        description = f"Application assigned to {caseworker['name']}"
    else:
        event_type = "REASSIGNED"
        description = f"Application reassigned to {caseworker['name']}"

    application_history.append({
        "reference": reference,
        "event_type": event_type,
        "previous_status": previous_status if previous_status != new_status else None,
        "new_status": new_status if previous_status != new_status else None,
        "previous_caseworker_id": previous_caseworker_id,
        "new_caseworker_id": caseworker["id"],
        "description": description,
        "timestamp": datetime.now(timezone.utc)
    })

    return redirect(
        url_for("application_detail", reference=reference)
    )    

@app.route("/dashboard")
def dashboard():

    total_applications = len(application_list)

    unassigned_applications = sum(
        1
        for application in application_list
        if application["assigned_caseworker_id"] is None
    )

    applications_by_status = {
        status: sum(
            1
            for application in application_list
            if application["status"] == status
        )
        for status in ALLOWED_TRANSITIONS
    }

    applications_by_caseworker = {
        caseworker["name"]: sum(
            1
            for application in application_list
            if application["assigned_caseworker_id"] == caseworker["id"]
        )
        for caseworker in caseworker_list
    }

    return render_template(
        "dashboard.html",
        total_applications=total_applications,
        unassigned_applications=unassigned_applications,
        applications_by_status=applications_by_status,
        applications_by_caseworker=applications_by_caseworker
    )

if __name__ == "__main__":
    app.run(debug=True)
