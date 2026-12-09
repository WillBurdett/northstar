
import os
from urllib.parse import quote, unquote, urlparse

import requests


API_BASE_URL = os.getenv(
    "NORTHSTAR_API_URL",
    "http://localhost:8080/api"
)

TIMEOUT = 5


class ApiError(Exception):
    def __init__(self, message, status_code=None):
        super().__init__(message)
        self.status_code = status_code


def get_applications(status=None, search=None, caseworker_id=None):
    params = {
        "status": status,
        "search": search,
        "caseworkerId": caseworker_id
    }

    params = {
        key: value
        for key, value in params.items()
        if value is not None and value != ""
    }

    return _request("GET", "/applications", params=params)


def get_application(reference):
    reference = quote(reference, safe="")
    return _request("GET", f"/applications/{reference}")


def get_application_history(reference):
    reference = quote(reference, safe="")
    return _request("GET", f"/applications/{reference}/history")


def get_caseworkers():
    return _request("GET", "/caseworkers")


def get_applicants():
    return _request("GET", "/applicants")


def get_properties():
    return _request("GET", "/properties")


def get_application_types():
    return _request("GET", "/application-types")


def get_dashboard():
    return _request("GET", "/dashboard")


def create_application(
    applicant_id,
    property_id,
    application_type_id,
    changed_by,
    notes=None
):
    payload = {
        "applicantId": applicant_id,
        "propertyId": property_id,
        "applicationTypeId": application_type_id,
        "changedBy": changed_by,
        "notes": notes
    }

    response = _request(
        "POST",
        "/applications",
        json=payload,
        return_response=True
    )

    location = response.headers.get("Location")

    if not location:
        raise ApiError(
            "Application was created, but the API did not return a Location header."
        )

    reference = unquote(
        urlparse(location).path.rstrip("/").split("/")[-1]
    )

    if not reference:
        raise ApiError(
            "Application was created, but its reference could not be read."
        )

    return reference


def update_application_status(reference, new_status, changed_by, notes=None):
    reference = quote(reference, safe="")

    payload = {
        "newStatus": new_status,
        "changedBy": changed_by,
        "notes": notes
    }

    return _request(
        "PATCH",
        f"/applications/{reference}/status",
        json=payload
    )


def update_application_assignment(
    reference,
    caseworker_id,
    changed_by,
    notes=None
):
    reference = quote(reference, safe="")

    payload = {
        "caseworkerId": caseworker_id,
        "changedBy": changed_by,
        "notes": notes
    }

    return _request(
        "PATCH",
        f"/applications/{reference}/assignment",
        json=payload
    )


def _request(
    method,
    endpoint,
    params=None,
    json=None,
    return_response=False
):
    try:
        response = requests.request(
            method,
            f"{API_BASE_URL}{endpoint}",
            params=params,
            json=json,
            timeout=TIMEOUT
        )

        response.raise_for_status()

        if return_response:
            return response

        if response.status_code == 204:
            return None

        if not response.content:
            return None

        return response.json()

    except requests.HTTPError as exception:
        response = exception.response

        message = (
            response.text.strip()
            if response is not None and response.text
            else str(exception)
        )

        status_code = (
            response.status_code
            if response is not None
            else None
        )

        raise ApiError(message, status_code) from exception

    except requests.RequestException as exception:
        raise ApiError(
            f"Unable to communicate with Northstar API: {exception}"
        ) from exception
