gcloud run deploy rag-service \
    --image=us-central1-docker.pkg.dev/synapse-497517/synapse-images/rag-service:v1 \
    --region=us-central1 \
    --vpc-connector=rag-vpc-connector \
    --vpc-egress=all-traffic \
    --allow-unauthenticated \
    --port=8410 \
    --memory=1Gi \
    --cpu=1 \
    --timeout=300 \
    --set-secrets=MONGODB_URI=mongodb-uri:latest \
    --set-env-vars="STORAGE_BACKEND=mongodb,MONGODB_DATABASE=rag_db_vertex,MONGODB_VECTOR_INDEX=chunks_vector_idx,EMBEDDING_PROVIDER=vertex,EMBEDDING_MODEL=text-multilingual-embedding-002,EMBEDDING_DIMENSIONS=768,
  EMBEDDING_BATCH_SIZE=100,LLM_PROVIDER=vertex,LLM_MODEL=gemini-2.5-flash,HYBRID_ENABLED=true,RERANK_ENABLED=false,RERANK_PROVIDER=vertex,GOOGLE_CLOUD_PROJECT=synapse-497517,VERTEX_LOCATION=us-central1" \
    --project=synapse-497517