from app.preprocessing import (
    preprocess_sales,
    customer_features
)


def calculate_risk(recency, frequency):

    # Recency risk
    if recency >= 365:
        recency_score = 70

    elif recency >= 180:
        recency_score = 55

    elif recency >= 90:
        recency_score = 35

    elif recency >= 30:
        recency_score = 15

    else:
        recency_score = 0

    # Frequency risk
    if frequency == 1:
        frequency_score = 30

    elif frequency <= 3:
        frequency_score = 20

    elif frequency <= 5:
        frequency_score = 10

    else:
        frequency_score = 0

    return min(
        recency_score + frequency_score,
        100
    )


def get_risk_level(score):

    if score >= 70:
        return "High"

    elif score >= 40:
        return "Medium"

    return "Low"


def get_recommendation(risk, monetary):

    if risk == "High":

        if monetary >= 500000:
            return (
                "Priority follow-up with this "
                "high-value customer."
            )

        return (
            "Contact the customer and understand "
            "the reason for inactivity."
        )

    elif risk == "Medium":

        return (
            "Send personalized offers and "
            "encourage repeat purchases."
        )

    return (
        "Maintain customer satisfaction "
        "and provide loyalty benefits."
    )


def predict_churn(records):

    df = preprocess_sales(records)

    customers = customer_features(df)

    results = []

    for _, row in customers.iterrows():

        customer_id = int(row["customerId"])

        recency = int(row["recency"])

        frequency = int(row["frequency"])

        monetary = float(row["monetary"])

        score = calculate_risk(
            recency,
            frequency
        )

        risk = get_risk_level(score)

        recommendation = get_recommendation(
            risk,
            monetary
        )

        results.append({

            "customerId": customer_id,

            "recencyDays": recency,

            "totalPurchases": frequency,

            "totalPurchaseValue": round(
                monetary, 2
            ),

            "riskScore": score,

            "riskLevel": risk,

            "recommendation": recommendation

        })

    results.sort(
        key=lambda customer: customer["riskScore"],
        reverse=True
    )

    total = len(results)

    high_risk = sum(
        customer["riskLevel"] == "High"
        for customer in results
    )

    medium_risk = sum(
        customer["riskLevel"] == "Medium"
        for customer in results
    )

    low_risk = sum(
        customer["riskLevel"] == "Low"
        for customer in results
    )

    high_risk_value = sum(
        customer["totalPurchaseValue"]
        for customer in results
        if customer["riskLevel"] == "High"
    )

    return {

        "status": "success",

        "model": "RFM-based Rule Scoring",

        "totalCustomers": total,

        "highRiskCustomers": high_risk,

        "mediumRiskCustomers": medium_risk,

        "lowRiskCustomers": low_risk,

        "highRiskCustomerRate": round(
            high_risk / total * 100, 2
        ) if total else 0,

        "highRiskHistoricalPurchaseValue": round(
            high_risk_value, 2
        ),

        "customers": results,

        "warnings": [
            "Risk scores are rule-based estimates.",
            "Scores are not churn probabilities.",
            "Only purchasing customers are included."
        ]

    }