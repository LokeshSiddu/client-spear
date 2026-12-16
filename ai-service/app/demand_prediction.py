import pandas as pd
import numpy as np

from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error

from app.preprocessing import preprocess_sales


def predict_product_demand(records, forecast_months=3):

    df = preprocess_sales(records)

    current_month = (
        pd.Timestamp.today()
        .normalize()
        .replace(day=1)
    )

    future_dates = pd.date_range(
        start=current_month,
        periods=forecast_months,
        freq="MS"
    )

    results = []
    skipped_products = []

    # Group historical sales by product
    for product, group in df.groupby("productName"):

        monthly = (
            group.set_index("saleDate")["quantity"]
            .resample("MS")
            .sum()
        )

        # Remove incomplete boundary months
        monthly = monthly[
            monthly.index < current_month
        ]

        monthly = monthly.iloc[1:]

        # Check whether sufficient data exists
        if len(monthly) < 6:

            skipped_products.append({
                "productName": str(product),
                "reason": "Insufficient historical months"
            })

            continue

        if monthly.index[-1] < (
            current_month - pd.DateOffset(months=1)
        ):

            skipped_products.append({
                "productName": str(product),
                "reason": "Recent sales history is missing"
            })

            continue

        # Prepare training data
        X = np.arange(
            len(monthly)
        ).reshape(-1, 1)

        y = monthly.to_numpy(dtype=float)

        test_size = max(
            2,
            int(np.ceil(len(monthly) * 0.2))
        )

        split = len(monthly) - test_size

        X_train = X[:split]
        X_test = X[split:]

        y_train = y[:split]
        y_test = y[split:]

        # Train Linear Regression
        model = LinearRegression()

        model.fit(X_train, y_train)

        test_predictions = np.maximum(
            model.predict(X_test),
            0
        )

        mae = mean_absolute_error(
            y_test,
            test_predictions
        )

        # Compare with last-month baseline
        baseline = np.full(
            len(y_test),
            y_train[-1],
            dtype=float
        )

        baseline_mae = mean_absolute_error(
            y_test,
            baseline
        )

        use_regression = mae <= baseline_mae

        # Retrain using all historical months
        model.fit(X, y)

        future_X = np.arange(
            len(monthly),
            len(monthly) + forecast_months
        ).reshape(-1, 1)

        if use_regression:

            predictions = np.maximum(
                model.predict(future_X),
                0
            )

            model_name = "Linear Regression"

        else:

            predictions = np.full(
                forecast_months,
                y[-1],
                dtype=float
            )

            model_name = "Last Month Baseline"

        predictions = np.rint(
            predictions
        ).astype(int)

        forecast = []

        for date, quantity in zip(
            future_dates,
            predictions
        ):

            forecast.append({
                "month": date.strftime("%Y-%m"),
                "predictedQuantity": int(quantity)
            })

        average_quantity = float(
            monthly.tail(3).mean()
        )

        next_quantity = int(predictions[0])

        if average_quantity == 0:

            growth = None

            trend = (
                "Increasing"
                if next_quantity > 0
                else "Stable"
            )

        else:

            growth = (
                (next_quantity - average_quantity)
                / average_quantity
            ) * 100

            if growth > 10:
                trend = "Increasing"

            elif growth < -10:
                trend = "Decreasing"

            else:
                trend = "Stable"

        # Generate inventory recommendations
        if trend == "Increasing":

            recommendation = (
                "Review stock availability and "
                "prepare for higher demand."
            )

        elif trend == "Decreasing":

            recommendation = (
                "Review purchasing plans to "
                "avoid excess inventory."
            )

        else:

            recommendation = (
                "Maintain inventory planning "
                "and monitor demand."
            )

        results.append({

            "productName": str(product),

            "model": model_name,

            "historicalMonths": len(monthly),

            "historicalUnitsSold": int(
                group["quantity"].sum()
            ),

            "averageMonthlyDemand": round(
                average_quantity, 2
            ),

            "nextMonthDemand": next_quantity,

            "totalPredictedDemand": int(
                predictions.sum()
            ),

            "demandGrowth": (
                round(growth, 2)
                if growth is not None
                else None
            ),

            "demandTrend": trend,

            "linearRegressionMAE": round(
                float(mae), 2
            ),

            "baselineMAE": round(
                float(baseline_mae), 2
            ),

            "forecast": forecast,

            "recommendation": recommendation

        })

    results.sort(
        key=lambda item: item["totalPredictedDemand"],
        reverse=True
    )

    return {

        "status": "success",

        "forecastMonths": forecast_months,

        "totalProducts": int(
            df["productName"].nunique()
        ),

        "predictedProducts": len(results),

        "skippedProductsCount": len(
            skipped_products
        ),

        "totalPredictedUnits": sum(
            item["totalPredictedDemand"]
            for item in results
        ),

        "increasingDemandProducts": sum(
            item["demandTrend"] == "Increasing"
            for item in results
        ),

        "decreasingDemandProducts": sum(
            item["demandTrend"] == "Decreasing"
            for item in results
        ),

        "products": results,

        "skippedProducts": skipped_products,

        "warnings": [
            "Predictions are estimates.",
            "Missing months are treated as zero sales.",
            "Sales quantities may not reflect unmet demand.",
            "At least 24 months of complete data is recommended.",
            "Inventory levels are not included."
        ]

    }