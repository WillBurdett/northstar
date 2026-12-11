
import requests

from unittest.mock import MagicMock, patch

from api_client import (
    ApiError,
    _request,
    get_applications,
    create_application
)


API_URL = "http://localhost:8080/api"


def test_request_returns_json_response():
    mock_response = MagicMock()
    mock_response.status_code = 200
    mock_response.content = b'{"reference": "NS-1010"}'
    mock_response.json.return_value = {
        "reference": "NS-1010"
    }

    with patch(
        "api_client.requests.request",
        return_value=mock_response
    ) as mock_request:

        result = _request("GET", "/applications/NS-1010")

    assert result == {"reference": "NS-1010"}

    mock_request.assert_called_once_with(
        "GET",
        f"{API_URL}/applications/NS-1010",
        params=None,
        json=None,
        timeout=5
    )


def test_request_returns_none_for_no_content_response():
    mock_response = MagicMock()
    mock_response.status_code = 204
    mock_response.content = b""

    with patch(
        "api_client.requests.request",
        return_value=mock_response
    ):
        result = _request("PATCH", "/applications/NS-1010/status")

    assert result is None


def test_request_converts_http_error_to_api_error():
    mock_response = MagicMock()
    mock_response.status_code = 404
    mock_response.text = "Application not found"

    http_error = requests.HTTPError(
        "404 Client Error",
        response=mock_response
    )

    with patch(
        "api_client.requests.request"
    ) as mock_request:

        mock_request.return_value.raise_for_status.side_effect = http_error

        try:
            _request("GET", "/applications/NS-9999")
            assert False, "Expected ApiError"
        except ApiError as exception:
            assert exception.status_code == 404
            assert str(exception) == "Application not found"


def test_request_converts_connection_error_to_api_error():
    with patch(
        "api_client.requests.request",
        side_effect=requests.ConnectionError("Connection refused")
    ):
        try:
            _request("GET", "/applications")
            assert False, "Expected ApiError"
        except ApiError as exception:
            assert exception.status_code is None
            assert "Unable to communicate with Northstar API" in str(exception)


def test_get_applications_sends_filter_parameters():
    mock_response = MagicMock()
    mock_response.status_code = 200
    mock_response.content = b"[]"
    mock_response.json.return_value = []

    with patch(
        "api_client.requests.request",
        return_value=mock_response
    ) as mock_request:

        result = get_applications(
            status="ASSIGNED",
            search="Alex",
            caseworker_id=2
        )

    assert result == []

    mock_request.assert_called_once_with(
        "GET",
        f"{API_URL}/applications",
        params={
            "status": "ASSIGNED",
            "search": "Alex",
            "caseworkerId": 2
        },
        json=None,
        timeout=5
    )


def test_create_application_extracts_reference_from_location():
    mock_response = MagicMock()
    mock_response.status_code = 201
    mock_response.headers = {
        "Location": "http://localhost:8080/api/applications/NS-1011"
    }

    with patch(
        "api_client.requests.request",
        return_value=mock_response
    ) as mock_request:

        reference = create_application(
            applicant_id=1,
            property_id=2,
            application_type_id=3,
            changed_by="Admin Staff",
            notes="Test application"
        )

    assert reference == "NS-1011"

    mock_request.assert_called_once_with(
        "POST",
        f"{API_URL}/applications",
        params=None,
        json={
            "applicantId": 1,
            "propertyId": 2,
            "applicationTypeId": 3,
            "changedBy": "Admin Staff",
            "notes": "Test application"
        },
        timeout=5
    )
