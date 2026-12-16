import pandas as pd
import numpy as np


REQUIRED_COLUMNS = [
    "id",
    "customerId",
    "productName",
    "category",
    "quantity",
    "totalAmount",
    "saleDate"
]


def preprocess_sales(records):

    if not records:
        raise ValueError("No historical sales data available")

    df = pd.DataFrame(records)

    missing_columns = [
        column for column in REQUIRED_COLUMNS
        if column not in df.columns
    ]

    if missing_columns:
        raise ValueError(
            f"Missing columns: {missing_columns}"
        )

    # Convert dates
    df["saleDate"] = pd.to_datetime(
        df["saleDate"],
        errors="coerce"
    )

    # Convert numerical columns
    df["quantity"] = pd.to_numeric(
        df["quantity"],
        errors="coerce"
    )

    df["totalAmount"] = pd.to_numeric(
        df["totalAmount"],
        errors="coerce"
    )

    # Remove invalid records
    df = df.dropna(
        subset=[
            "id",
            "customerId",
            "saleDate",
            "quantity",
            "totalAmount"
        ]
    )

    df = df[
        np.isfinite(df["quantity"]) &
        np.isfinite(df["totalAmount"]) &
        (df["quantity"] > 0) &
        (df["totalAmount"] >= 0) &
        (df["saleDate"] <= pd.Timestamp.today().normalize())
    ].copy()

    # Remove duplicate transactions
    df = df.drop_duplicates(subset=["id"])

    # Fill missing categories
    df["category"] = (
        df["category"]
        .fillna("Uncategorized")
        .replace("", "Uncategorized")
    )

    if df.empty:
        raise ValueError("No valid sales records available")

    # Extract useful date features
    df["year"] = df["saleDate"].dt.year

    df["month"] = df["saleDate"].dt.month

    df["quarter"] = df["saleDate"].dt.quarter

    df["dayOfWeek"] = df["saleDate"].dt.dayofweek

    df["revenuePerUnit"] = (
        df["totalAmount"] / df["quantity"]
    )

    # Arrange records chronologically
    df = df.sort_values("saleDate")

    return df.reset_index(drop=True)


def monthly_sales(df):

    result = (
        df.set_index("saleDate")
        .resample("MS")
        .agg(
            revenue=("totalAmount", "sum"),
            quantity=("quantity", "sum"),
            transactions=("id", "count")
        )
        .reset_index()
    )

    result["month"] = (
        result["saleDate"].dt.strftime("%Y-%m")
    )

    return result[
        [
            "month",
            "revenue",
            "quantity",
            "transactions"
        ]
    ]


def yearly_sales(df):

    result = (
        df.groupby("year")
        .agg(
            revenue=("totalAmount", "sum"),
            quantity=("quantity", "sum"),
            transactions=("id", "count")
        )
        .reset_index()
    )

    return result


def customer_features(df):

    reference_date = pd.Timestamp.today().normalize()

    result = (
        df.groupby("customerId")
        .agg(
            frequency=("id", "count"),
            monetary=("totalAmount", "sum"),
            lastPurchase=("saleDate", "max")
        )
        .reset_index()
    )

    result["recency"] = (
        reference_date - result["lastPurchase"]
    ).dt.days

    result["averagePurchase"] = (
        result["monetary"] / result["frequency"]
    )

    result = result.drop(columns=["lastPurchase"])

    return result