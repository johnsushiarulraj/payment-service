CLUSTER_NAME=template-local
NAMESPACE=payments
IMAGE=payment-service:local
HELM_CHART=./infrastructure/helm/payment-service
HELM_VALUES=./infrastructure/helm/payment-service/values-local.yaml
SERVICE?=payment-service

.PHONY: build test docker-build load deploy redeploy status logs teardown cluster-create cluster-delete

build:
	mvn clean package -DskipTests

test:
	mvn verify

docker-build:
	docker build -t $(IMAGE) .

load:
	kind load docker-image $(IMAGE) --name $(CLUSTER_NAME)

deploy:
	helm upgrade --install payment-service $(HELM_CHART) \
		-f $(HELM_VALUES) \
		-n $(NAMESPACE) \
		--wait

redeploy: build docker-build load deploy

status:
	kubectl get pods -n $(NAMESPACE)
	kubectl get services -n $(NAMESPACE)
	kubectl get ingress -n $(NAMESPACE)

logs:
	kubectl logs -f deployment/$(SERVICE) -n $(NAMESPACE)

teardown:
	helm uninstall payment-service -n $(NAMESPACE) || true

cluster-create:
	kind create cluster --config infrastructure/kind/cluster-config.yaml --name $(CLUSTER_NAME)

cluster-delete:
	kind delete cluster --name $(CLUSTER_NAME)
