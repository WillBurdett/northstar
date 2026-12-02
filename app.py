
from flask import Flask, render_template, request, redirect, url_for
from statuses import (
    is_valid_transition, 
    ALLOWED_TRANSITIONS
    )

app = Flask(__name__)

application_list = [
    {
        "reference": "APP-001",
        "applicant": "Alice Brown",
        "status": "SUBMITTED"
    },
    {
        "reference": "APP-002",
        "applicant": "James Smith",
        "status": "IN_PROGRESS"
    }
]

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
    )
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

    current_status = application["status"]

    if not is_valid_transition(current_status, new_status):
        return "Invalid status transition", 400

    application["status"] = new_status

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
        status = request.form.get("status", "").strip()

        allowed_statuses = [
            "SUBMITTED",
            "IN_PROGRESS",
            "COMPLETED"
        ]

        if not reference:
            error = "Application reference is required."

        elif not applicant:
            error = "Applicant name is required."

        elif any(
            application["reference"] == reference
            for application in application_list
        ):
            error = "That application reference already exists."

        elif status not in allowed_statuses:
            error = "Invalid application status."

        if error is None:

            new_application = {
                "reference": reference,
                "applicant": applicant,
                "status": status
            }

            application_list.append(new_application)

            return redirect(url_for("applications"))

    return render_template(
        "create_application.html",
        error=error
    )

if __name__ == "__main__":
    app.run(debug=True)
