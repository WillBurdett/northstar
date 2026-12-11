import re
from datetime import datetime

from flask import (
    Flask,
    render_template,
    request,
    redirect,
    url_for
)

from statuses import ALLOWED_TRANSITIONS

from api_client import (
    ApiError,
    get_applications,
    get_application,
    get_application_history,
    get_caseworkers,
    get_applicants,
    get_properties,
    get_application_types,
    get_dashboard,
    create_application as create_application_api,
    update_application_status,
    update_application_assignment
)


app = Flask(__name__)


def handle_api_error(exception):
    if exception.status_code == 404:
        return "Application not found", 404

    if exception.status_code == 400:
        return str(exception), 400

    if exception.status_code is not None and exception.status_code >= 500:
        return "The Northstar API encountered an error.", 502

    return (
        "Unable to communicate with the Northstar API. "
        "Please check that the backend is running.",
        503
    )



def format_timestamp(timestamp):
    if not timestamp:
        return "—"

    try:
        timestamp_string = str(timestamp).replace("Z", "+00:00")

        # Normalise fractional seconds to six digits for Python 3.9.
        timestamp_string = re.sub(
            r"\.(\d{1,6})(?=[+-]\d{2}:\d{2}$)",
            lambda match: "." + match.group(1).ljust(6, "0"),
            timestamp_string
        )

        parsed = datetime.fromisoformat(timestamp_string)

        return parsed.strftime("%d %B %Y, %H:%M:%S")

    except (ValueError, TypeError) as exception:
        print("TIMESTAMP PARSE ERROR:", repr(exception))
        return str(timestamp)



def render_create_application(error=None, form_data=None, status_code=200):
    if form_data is None:
        form_data = {}

    try:
        applicants = get_applicants()
        properties = get_properties()
        application_types = get_application_types()

    except ApiError as exception:
        return handle_api_error(exception)

    return render_template(
        "create_application.html",
        applicants=applicants,
        properties=properties,
        application_types=application_types,
        error=error,
        form_data=form_data
    ), status_code


@app.route("/")
def home():
    return redirect(url_for("dashboard"))


@app.route("/dashboard")
def dashboard():
    try:
        dashboard_data = get_dashboard()

    except ApiError as exception:
        return handle_api_error(exception)

    return render_template(
        "dashboard.html",
        dashboard=dashboard_data
    )


@app.route("/applications")
def applications():
    search_query = request.args.get("search", "").strip()
    status_filter = request.args.get("status", "").strip()

    try:
        application_results = get_applications(
            status=status_filter,
            search=search_query
        )

    except ApiError as exception:
        return handle_api_error(exception)

    return render_template(
        "applications.html",
        applications=application_results,
        search_query=search_query,
        status_filter=status_filter
    )


@app.route("/applications/<reference>")
def application_detail(reference):

    try:
        application = get_application(reference)
        print("SUBMITTED:", repr(application.get("submittedAt")))
        print("UPDATED:", repr(application.get("updatedAt")))
        caseworkers = get_caseworkers()

    except ApiError as exception:
        return handle_api_error(exception)

    allowed_transitions = ALLOWED_TRANSITIONS.get(
        application["status"],
        []
    )

    application["submittedAt"] = format_timestamp(
        application.get("submittedAt")
    )

    application["updatedAt"] = format_timestamp(
        application.get("updatedAt")
    )

    print("FORMATTED SUBMITTED:", repr(application["submittedAt"]))
    print("FORMATTED UPDATED:", repr(application["updatedAt"]))

    return render_template(
        "application_detail.html",
        application=application,
        allowed_transitions=allowed_transitions,
        caseworkers=caseworkers,
        error=request.args.get("error")
    )


@app.route(
    "/applications/<reference>/status",
    methods=["POST"]
)
def update_application_status_page(reference):

    new_status = request.form.get("status", "").strip()
    notes = request.form.get("notes", "").strip()

    if not new_status:
        return "A new status is required.", 400

    try:
        update_application_status(
            reference=reference,
            new_status=new_status,
            changed_by="Caseworker",
            notes=notes or None
        )

    except ApiError as exception:
        if exception.status_code == 404:
            return handle_api_error(exception)

        return redirect(
            url_for(
                "application_detail",
                reference=reference,
                error=str(exception)
            )
        )

    return redirect(
        url_for("application_detail", reference=reference)
    )




@app.route("/applications/<reference>/assignment", methods=["POST"])
def assign_application(reference):
    caseworker_id = request.form.get("caseworker_id", "").strip()
    notes = request.form.get("notes", "").strip()

    try:
        caseworker_id = int(caseworker_id)
        if caseworker_id <= 0:
            raise ValueError
    except ValueError:
        return redirect(url_for(
            "application_detail",
            reference=reference,
            error="Please select a valid caseworker."
        ))

    try:
        update_application_assignment(
            reference=reference,
            caseworker_id=caseworker_id,
            changed_by="Manager",
            notes=notes or None
        )

    except ApiError as exception:
        if exception.status_code == 404:
            return handle_api_error(exception)

        if exception.status_code == 400:
            error_message = (
                "The assignment could not be saved. "
                "The selected caseworker may already be assigned "
                "or may not be eligible. Please choose a different "
                "active caseworker."
            )
        else:
            error_message = (
                "An unexpected error occurred while saving "
                "the assignment. Please try again."
            )

        return redirect(url_for(
            "application_detail",
            reference=reference,
            error=error_message
        ))

    return redirect(url_for(
        "application_detail",
        reference=reference
    ))


@app.route("/applications/<reference>/history")
def application_history_page(reference):

    try:
        application = get_application(reference)
        history = get_application_history(reference)

    except ApiError as exception:
        return handle_api_error(exception)

    for event in history:
        event["changedAtDisplay"] = format_timestamp(
            event.get("changedAt")
        )

    return render_template(
        "application_history.html",
        application=application,
        history=history
    )


@app.route("/applications/new", methods=["GET", "POST"])
def create_application():

    if request.method == "GET":
        return render_create_application()

    form_data = {
        "applicant_id": request.form.get("applicant_id", ""),
        "property_id": request.form.get("property_id", ""),
        "application_type_id": request.form.get(
            "application_type_id",
            ""
        ),
        "notes": request.form.get("notes", "").strip()
    }

    try:
        applicant_id = int(form_data["applicant_id"])
        property_id = int(form_data["property_id"])
        application_type_id = int(form_data["application_type_id"])

        if min(
            applicant_id,
            property_id,
            application_type_id
        ) <= 0:
            raise ValueError

    except ValueError:
        return render_create_application(
            error="Please select a valid applicant, property and application type.",
            form_data=form_data,
            status_code=400
        )

    try:
        reference = create_application_api(
            applicant_id=applicant_id,
            property_id=property_id,
            application_type_id=application_type_id,
            changed_by="Admin Staff",
            notes=form_data["notes"] or None
        )

    except ApiError as exception:
        if exception.status_code == 400:
            return render_create_application(
                error=str(exception),
                form_data=form_data,
                status_code=400
            )

        return handle_api_error(exception)

    return redirect(
        url_for("application_detail", reference=reference)
    )

@app.route("/health")
def health():
    return "OK", 200

if __name__ == "__main__":
    app.run(debug=True)
    
