from app.preprocessing import preprocess_sales

from app.sales_forecasting import forecast_sales

from app.churn_prediction import predict_churn

from app.demand_prediction import predict_product_demand


def generate_recommendations(records):

    df = preprocess_sales(records)

    recommendations = []

    def add_recommendation(
        category,
        priority,
        title,
        description,
        action,
        customer_id=None,
        product_name=None
    ):

        recommendations.append({
            "category": category,
            "priority": priority,
            "title": title,
            "description": description,
            "action": action,
            "customerId": customer_id,
            "productName": product_name
        })

    # 1. Sales forecasting recommendations

    try:

        sales = forecast_sales(records, 3)

        historical = sales["historicalSales"]

        recent_average = sum(
            item["actualRevenue"]
            for item in historical[-3:]
        ) / 3

        predicted_revenue = (
            sales["forecast"][0]["predictedRevenue"]
        )

        if recent_average > 0:

            growth = (
                (predicted_revenue - recent_average)
                / recent_average
            ) * 100

            if growth < -10:

                add_recommendation(
                    "Sales",
                    "High",
                    "Possible revenue decline",
                    f"Predicted revenue is {abs(growth):.1f}% "
                    "below the recent monthly average.",
                    "Review sales strategy and customer outreach."
                )

            elif growth > 10:

                add_recommendation(
                    "Sales",
                    "Medium",
                    "Revenue growth opportunity",
                    f"Predicted revenue is {growth:.1f}% "
                    "above the recent monthly average.",
                    "Review staffing, inventory and sales capacity."
                )

            else:

                add_recommendation(
                    "Sales",
                    "Low",
                    "Stable revenue forecast",
                    "Revenue is expected to remain near "
                    "the recent monthly average.",
                    "Maintain sales efforts and monitor performance."
                )

        else:

            add_recommendation(
                "Sales",
                "Medium",
                "Revenue trend needs review",
                "Recent average revenue is zero.",
                "Verify historical data before interpreting growth."
            )

    except ValueError:

        sales = None

        add_recommendation(
            "Data Quality",
            "Medium",
            "Insufficient sales history",
            "Reliable sales forecasting requires "
            "more complete historical data.",
            "Import additional historical sales records."
        )

    # 2. Customer retention recommendations

    churn = predict_churn(records)

    for customer in churn["customers"]:

        customer_id = customer["customerId"]

        risk = customer["riskLevel"]

        value = customer["totalPurchaseValue"]

        days = customer["recencyDays"]

        if risk == "High":

            if value >= 500000:

                add_recommendation(
                    "Customer Retention",
                    "High",
                    "High-value customer needs attention",
                    f"Customer #{customer_id} has spent "
                    f"INR {value:,.2f} and has not purchased "
                    f"for {days} days.",
                    "Arrange a personalized follow-up.",
                    customer_id=customer_id
                )

            else:

                add_recommendation(
                    "Customer Retention",
                    "High",
                    "Inactive customer detected",
                    f"Customer #{customer_id} has not "
                    f"purchased for {days} days.",
                    "Contact the customer and review their needs.",
                    customer_id=customer_id
                )

        elif risk == "Medium":

            add_recommendation(
                "Customer Retention",
                "Medium",
                "Customer engagement opportunity",
                f"Customer #{customer_id} has a "
                "medium inactivity risk score.",
                "Consider personalized offers.",
                customer_id=customer_id
            )

        elif customer["totalPurchases"] >= 3:

            add_recommendation(
                "Customer Loyalty",
                "Low",
                "Reward a regular customer",
                f"Customer #{customer_id} has made "
                f"{customer['totalPurchases']} purchases.",
                "Consider loyalty benefits.",
                customer_id=customer_id
            )

    # 3. Product demand recommendations

    demand = predict_product_demand(records, 3)

    for product in demand["products"]:

        name = product["productName"]

        trend = product["demandTrend"]

        quantity = product["nextMonthDemand"]

        if trend == "Increasing":

            add_recommendation(
                "Inventory",
                "Medium",
                "Increasing product demand",
                f"{name} has an estimated demand "
                f"of {quantity} units in the first forecast month.",
                "Review current stock and supplier availability.",
                product_name=name
            )

        elif trend == "Decreasing":

            add_recommendation(
                "Inventory",
                "Medium",
                "Decreasing product demand",
                f"Predicted demand for {name} is declining.",
                "Review purchasing plans to avoid excess stock.",
                product_name=name
            )

    if demand["skippedProductsCount"] > 0:

        add_recommendation(
            "Data Quality",
            "Medium",
            "Incomplete product sales history",
            f"{demand['skippedProductsCount']} products "
            "could not be forecast.",
            "Review and import missing product sales records."
        )

    # 4. Data quality recommendations

    if len(df) < 100:

        add_recommendation(
            "Data Quality",
            "Medium",
            "Limited historical transactions",
            f"Only {len(df)} valid transactions are available.",
            "Collect more representative business data "
            "before relying on predictions."
        )

    # 5. Sort recommendations by priority

    priority_order = {
        "High": 0,
        "Medium": 1,
        "Low": 2
    }

    recommendations.sort(
        key=lambda item: priority_order[item["priority"]]
    )

    for index, item in enumerate(recommendations, start=1):

        item["id"] = index

    # 6. Calculate recommendation statistics

    high = sum(
        item["priority"] == "High"
        for item in recommendations
    )

    medium = sum(
        item["priority"] == "Medium"
        for item in recommendations
    )

    low = sum(
        item["priority"] == "Low"
        for item in recommendations
    )

    return {

        "status": "success",

        "engine": "Hybrid ML and Rule-Based Recommendations",

        "totalRecommendations": len(recommendations),

        "highPriority": high,

        "mediumPriority": medium,

        "lowPriority": low,

        "recommendations": recommendations,

        "warnings": [
            "Recommendations are decision-support suggestions.",
            "Forecasts and risk scores contain uncertainty.",
            "Review business conditions before taking action."
        ]

    }