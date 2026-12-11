from api_client import ApiError
from unittest.mock import patch


def test_home_redirects_to_dashboard(client):
    response = client.get("/")

    assert response.status_code == 302
    assert response.headers["Location"].endswith("/dashboard")


def test_dashboard_renders_successfully(client):
    dashboard_data = {
        "totalApplications": 9,
        "unassignedApplications": 6,
        "applicationsByStatus": [
            {"status": "SUBMITTED", "count": 5},
            {"status": "ASSIGNED", "count": 2},
            {"status": "IN_PROGRESS", "count": 1},
            {"status": "AWAITING_INFORMATION", "count": 1},
            {"status": "COMPLETED", "count": 0},
            {"status": "REJECTED", "count": 0}
        ],
        "workloadByCaseworker": [
            {
                "caseworkerId": 2,
                "caseworkerName": "David Wilson",
                "applicationCount": 1
            }
        ]
    }

    with patch("app.get_dashboard", return_value=dashboard_data):
        response = client.get("/dashboard")

    assert response.status_code == 200
    assert b"David Wilson" in response.data
    assert b"9" in response.data


def test_applications_page_renders_successfully(client):
    applications = [
        {
            "id": 10,
            "reference": "NS-1010",
            "applicantName": "Alex Morgan",
            "titleNumber": "AB123456",
            "address": "14 Example Street, London",
            "applicationType": "Change of ownership",
            "status": "SUBMITTED",
            "assignedCaseworker": None,
            "submittedAt": "09 December 2026, 10:00:00",
            "updatedAt": "09 December 2026, 10:00:00"
        }
    ]

    with patch("app.get_applications", return_value=applications):
        response = client.get("/applications")

    assert response.status_code == 200
    assert b"NS-1010" in response.data
    assert b"Alex Morgan" in response.data


def test_application_detail_renders_successfully(client):
    application = {
        "id": 10,
        "reference": "NS-1010",
        "applicantName": "Alex Morgan",
        "titleNumber": "AB123456",
        "address": "14 Example Street, London",
        "applicationType": "Change of ownership",
        "status": "SUBMITTED",
        "assignedCaseworker": None,
        "submittedAt": "2026-12-09T10:00:00.000000Z",
        "updatedAt": "2026-12-09T10:00:00.000000Z"
    }

    with patch("app.get_application", return_value=application), \
         patch("app.get_caseworkers", return_value=[]):

        response = client.get("/applications/NS-1010")

    assert response.status_code == 200
    assert b"NS-1010" in response.data
    assert b"Alex Morgan" in response.data
    assert b"09 December 2026" in response.data


def test_create_application_redirects_to_detail(client):
    with patch("app.create_application_api", return_value="NS-1011") as mock_create:
        response = client.post(
            "/applications/new",
            data={
                "applicant_id": "1",
                "property_id": "1",
                "application_type_id": "1",
                "notes": "Test application"
            }
        )

    assert response.status_code == 302
    assert response.headers["Location"].endswith("/applications/NS-1011")

    mock_create.assert_called_once_with(
        applicant_id=1,
        property_id=1,
        application_type_id=1,
        changed_by="Admin Staff",
        notes="Test application"
    )


def test_update_application_status_redirects_to_detail(client):
    with patch("app.update_application_status") as mock_update:
        response = client.post(
            "/applications/NS-1010/status",
            data={
                "status": "ASSIGNED",
                "notes": "Ready for allocation"
            }
        )

    assert response.status_code == 302
    assert response.headers["Location"].endswith("/applications/NS-1010")

    mock_update.assert_called_once_with(
        reference="NS-1010",
        new_status="ASSIGNED",
        changed_by="Caseworker",
        notes="Ready for allocation"
    )


def test_assign_caseworker_redirects_to_detail(client):
    with patch(
        "app.update_application_assignment"
    ) as mock_assignment:

        response = client.post(
            "/applications/NS-1010/assignment",
            data={
                "caseworker_id": "2",
                "notes": "Assigned for processing"
            }
        )

    assert response.status_code == 302
    assert response.headers["Location"].endswith("/applications/NS-1010")
    mock_assignment.assert_called_once()


def test_assign_caseworker_redirects_when_caseworker_id_is_invalid(client):
    response = client.post(
        "/applications/NS-1010/assignment",
        data={
            "caseworker_id": "",
            "notes": ""
        }
    )

    assert response.status_code == 302

    location = response.headers["Location"]

    assert "/applications/NS-1010" in location
    assert "error=" in location
    assert "Please+select+a+valid+caseworker" in location


def test_create_application_rejects_invalid_ids(client):
    with patch("app.get_applicants", return_value=[]), \
         patch("app.get_properties", return_value=[]), \
         patch("app.get_application_types", return_value=[]), \
         patch("app.create_application_api") as mock_create:

        response = client.post(
            "/applications/new",
            data={
                "applicant_id": "",
                "property_id": "1",
                "application_type_id": "1",
                "notes": ""
            }
        )

    assert response.status_code == 400
    assert b"Please select a valid applicant" in response.data
    mock_create.assert_not_called()


def test_create_application_displays_api_validation_error(client):
    with patch("app.get_applicants", return_value=[]), \
         patch("app.get_properties", return_value=[]), \
         patch("app.get_application_types", return_value=[]), \
         patch(
             "app.create_application_api",
             side_effect=ApiError("Invalid application details", 400)
         ):

        response = client.post(
            "/applications/new",
            data={
                "applicant_id": "1",
                "property_id": "1",
                "application_type_id": "1",
                "notes": ""
            }
        )

    assert response.status_code == 400
    assert b"Invalid application details" in response.data


def test_update_status_rejects_missing_status(client):
    with patch("app.update_application_status") as mock_update:
        response = client.post(
            "/applications/NS-1010/status",
            data={
                "status": "",
                "notes": "No status selected"
            }
        )

    assert response.status_code == 400
    assert b"A new status is required" in response.data
    mock_update.assert_not_called()


def test_update_status_handles_missing_application(client):
    with patch(
        "app.update_application_status",
        side_effect=ApiError("Application not found", 404)
    ):
        response = client.post(
            "/applications/NS-9999/status",
            data={
                "status": "ASSIGNED",
                "notes": ""
            }
        )

    assert response.status_code == 404
    assert b"Application not found" in response.data


def test_assign_caseworker_displays_friendly_error_for_duplicate_assignment(client):
    with patch(
        "app.update_application_assignment",
        side_effect=ApiError("Bad Request", 400)
    ):
        response = client.post(
            "/applications/NS-1010/assignment",
            data={
                "caseworker_id": "2",
                "notes": ""
            }
        )

    assert response.status_code == 302
    assert "error=" in response.headers["Location"]
