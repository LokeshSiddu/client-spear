import pandas as pd
import numpy as np

from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error
from sklearn.metrics import mean_squared_error

from app.preprocessing import (
    preprocess_sales,
    monthly_sales
)


def forecast_sales(records, forecast_months=3):

    # Step 1: Clean historical data
    df = preprocess_sales(records)

    # Step 2: Calculate monthly revenue
    monthly = monthly_sales(df)

    monthly["date"] = pd.to_datetime(
        monthly["month"] + "-01"
    )

    # Exclude the incomplete current month
    current_month = (
        pd.Timestamp.today()
        .normalize()
        .replace(day=1)
    )

    monthly = monthly[
        monthly["date"] < current_month
    ].copy()

    # Exclude potentially incomplete first month
    monthly = monthly.iloc[1:].reset_index(drop=True)

    if len(monthly) < 6:

        raise ValueError(
            "At least 6 complete historical months "
            "are required after excluding boundary months."
        )

    # Step 3: Prepare ML features
    monthly["monthIndex"] = np.arange(
        len(monthly)
    )

    X = monthly[["monthIndex"]].to_numpy()

    y = monthly["revenue"].to_numpy(
        dtype=float
    )

    # Step 4: Chronological train-test split
    test_size = max(
        2,
        int(np.ceil(len(monthly) * 0.2))
    )

    split_index = len(monthly) - test_size

    X_train = X[:split_index]
    X_test = X[split_index:]

    y_train = y[:split_index]
    y_test = y[split_index:]

    # Step 5: Train Linear Regression
    model = LinearRegression()

    model.fit(X_train, y_train)

    # Step 6: Evaluate predictions
    test_predictions = np.maximum(
        model.predict(X_test),
        0
    )

    mae = mean_absolute_error(
        y_test,
        test_predictions
    )

    rmse = np.sqrt(
        mean_squared_error(
            y_test,
            test_predictions
        )
    )

    # Compare against a simple baseline
    baseline_predictions = np.full(
        len(y_test),
        y_train[-1],
        dtype=float
    )

    baseline_mae = mean_absolute_error(
        y_test,
        baseline_predictions
    )

    # Step 7: Select the better model
    use_regression = mae <= baseline_mae

    # Retrain using all available history
    model.fit(X, y)

    last_month = monthly["date"].iloc[-1]

    # Forecast starts from the current month
    future_dates = pd.date_range(
        start=current_month,
        periods=forecast_months,
        freq="MS"
    )

    first_month = monthly["date"].iloc[0]

    future_indexes = np.array([
        (date.year - first_month.year) * 12
        + date.month - first_month.month
        for date in future_dates
    ]).reshape(-1, 1)

    if use_regression:

        future_predictions = np.maximum(
            model.predict(future_indexes),
            0
        )

        selected_model = "Linear Regression"

    else:

        future_predictions = np.full(
            forecast_months,
            y[-1],
            dtype=float
        )

        selected_model = "Last Month Baseline"

    # Step 8: Prepare historical values
    historical_data = []

    for _, row in monthly.iterrows():

        historical_data.append({
            "month": row["month"],
            "actualRevenue": round(
                float(row["revenue"]), 2
            )
        })

    # Step 9: Prepare future predictions
    forecast_data = []

    for date, revenue in zip(
        future_dates,
        future_predictions
    ):

        forecast_data.append({
            "month": date.strftime("%Y-%m"),
            "predictedRevenue": round(
                float(revenue), 2
            )
        })

    warnings = [
        "Forecasts are estimates, not guaranteed revenue.",
        "Missing months are assumed to have zero sales.",
        "Confirm that historical records are complete."
    ]

    if len(monthly) < 24:

        warnings.append(
            "Limited historical data. At least 24 "
            "complete months are recommended."
        )

    if last_month < (
        current_month - pd.DateOffset(months=1)
    ):

        warnings.append(
            "Recent historical months are missing."
        )

    # Step 10: Return forecasting results
    return {

        "status": "success",

        "model": selected_model,

        "historicalMonths": len(monthly),

        "trainingMonths": len(X_train),

        "testingMonths": len(X_test),

        "forecastMonths": forecast_months,

        "evaluation": {

            "linearRegressionMAE": round(
                float(mae), 2
            ),

            "linearRegressionRMSE": round(
                float(rmse), 2
            ),

            "baselineMAE": round(
                float(baseline_mae), 2
            )
        },

        "totalPredictedRevenue": round(
            sum(
                item["predictedRevenue"]
                for item in forecast_data
            ), 2
        ),

        "historicalSales": historical_data,

        "forecast": forecast_data,

        "warnings": warnings
    }
    