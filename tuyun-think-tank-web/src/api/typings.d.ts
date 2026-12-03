declare namespace API {
  type BaseResponseBoolean_ = {
    code?: number
    data?: boolean
    message?: string
  }

  type BaseResponseCreateOutPaintingTaskResponse_ = {
    code?: number
    data?: CreateOutPaintingTaskResponse
    message?: string
  }

  type BaseResponseGetOutPaintingTaskResponse_ = {
    code?: number
    data?: GetOutPaintingTaskResponse
    message?: string
  }

  type BaseResponseInteger_ = {
    code?: number
    data?: number
    message?: string
  }

  type BaseResponseListSpaceLevel_ = {
    code?: number
    data?: SpaceLevel[]
    message?: string
  }

  type BaseResponseListSpaceUserVO_ = {
    code?: number
    data?: SpaceUserVO[]
    message?: string
  }

  type BaseResponseLoginUserVO_ = {
    code?: number
    data?: LoginUserVO
    message?: string
  }

  type BaseResponseLong_ = {
    code?: number
    data?: number
    message?: string
  }

  type BaseResponsePagePicture_ = {
    code?: number
    data?: PagePicture_
    message?: string
  }

  type BaseResponsePagePictureVO_ = {
    code?: number
    data?: PagePictureVO_
    message?: string
  }

  type BaseResponsePageSpace_ = {
    code?: number
    data?: PageSpace_
    message?: string
  }

  type BaseResponsePageSpaceVO_ = {
    code?: number
    data?: PageSpaceVO_
    message?: string
  }

  type BaseResponsePageUserVO_ = {
    code?: number
    data?: PageUserVO_
    message?: string
  }

  type BaseResponsePicture_ = {
    code?: number
    data?: Picture
    message?: string
  }

  type BaseResponsePictureTagCategory_ = {
    code?: number
    data?: PictureTagCategory
    message?: string
  }

  type BaseResponsePictureVO_ = {
    code?: number
    data?: PictureVO
    message?: string
  }

  type BaseResponseListPictureSubmissionVO_ = {
    code?: number
    data?: PictureSubmissionVO[]
    message?: string
  }

  type BaseResponsePictureReviewWorkflowVO_ = {
    code?: number
    data?: API.PictureReviewWorkflowVO
    message?: string
  }

  type BaseResponsePictureReviewSummaryVO_ = {
    code?: number
    data?: API.PictureReviewSummaryVO
    message?: string
  }

  type BaseResponsePictureReviewTodoPageVO_ = {
    code?: number
    data?: API.PictureReviewTodoPageVO
    message?: string
  }

  type BaseResponsePictureRecognitionVO_ = {
    code?: number
    data?: PictureRecognitionVO
    message?: string
  }

  type BaseResponseSpace_ = {
    code?: number
    data?: Space
    message?: string
  }

  type BaseResponseSpaceUser_ = {
    code?: number
    data?: SpaceUser
    message?: string
  }

  type BaseResponseSpaceVO_ = {
    code?: number
    data?: SpaceVO
    message?: string
  }

  type BaseResponseString_ = {
    code?: number
    data?: string
    message?: string
  }

  type BaseResponseUser_ = {
    code?: number
    data?: User
    message?: string
  }

  type BaseResponseUserVO_ = {
    code?: number
    data?: UserVO
    message?: string
  }

  type CreateOutPaintingTaskResponse = {
    code?: string
    message?: string
    output?: Output
    requestId?: string
  }

  type CreatePictureOutPaintingTaskRequest = {
    parameters?: Parameters
    pictureId?: string
  }

  type DeleteRequest = {
    id?: string
  }

  type GetOutPaintingTaskResponse = {
    output?: Output1
    requestId?: string
  }

  type getPictureByIdUsingGETParams = {
    /** id */
    id?: string
  }

  type getPictureOutPaintingTaskUsingGETParams = {
    /** taskId */
    taskId?: string
  }

  type getPictureVOByIdUsingGETParams = {
    /** id */
    id?: string
  }

  type getSpaceByIdUsingGETParams = {
    /** id */
    id?: string
  }

  type getSpaceVOByIdUsingGETParams = {
    /** id */
    id?: string
  }

  type getUserByIdUsingGETParams = {
    /** id */
    id?: string
  }

  type getUserVOByIdUsingGETParams = {
    /** id */
    id?: string
  }

  type LoginUserVO = {
    createTime?: string
    id?: string
    updateTime?: string
    userAccount?: string
    userAvatar?: string
    userName?: string
    userProfile?: string
    userRole?: string
  }

  type Output = {
    taskId?: string
    taskStatus?: string
  }

  type Output1 = {
    code?: string
    endTime?: string
    message?: string
    outputImageUrl?: string
    scheduledTime?: string
    submitTime?: string
    taskId?: string
    taskMetrics?: TaskMetrics
    taskStatus?: string
  }

  type PagePicture_ = {
    current?: number
    pages?: number
    records?: Picture[]
    size?: number
    total?: number
  }

  type PagePictureVO_ = {
    current?: number
    pages?: number
    records?: PictureVO[]
    size?: number
    total?: number
  }

  type PageSpace_ = {
    current?: number
    pages?: number
    records?: Space[]
    size?: number
    total?: number
  }

  type PageSpaceVO_ = {
    current?: number
    pages?: number
    records?: SpaceVO[]
    size?: number
    total?: number
  }

  type PageUserVO_ = {
    current?: number
    pages?: number
    records?: UserVO[]
    size?: number
    total?: number
  }

  type Parameters = {
    n?: number
    seed?: number
    watermark?: boolean
    addWatermark?: boolean
    angle?: number
    bestQuality?: boolean
    bottomOffset?: number
    leftOffset?: number
    limitImageSize?: boolean
    outputRatio?: string
    rightOffset?: number
    topOffset?: number
    xScale?: number
    yScale?: number
  }

  type Picture = {
    category?: string
    createTime?: string
    editTime?: string
    id?: string
    introduction?: string
    isDraft?: number
    isDelete?: number
    name?: string
    picFormat?: string
    picHeight?: number
    picScale?: number
    picSize?: number
    picWidth?: number
    reviewMessage?: string
    reviewStatus?: number
    reviewTime?: string
    reviewerId?: string
    revision?: number
    riskLevel?: string
    detectionStatus?: number
    detectionReason?: string
    detectionAt?: string
    autoReviewed?: number
    spaceId?: string
    spaceType?: string
    tags?: string
    thumbnailUrl?: string
    updateTime?: string
    url?: string
    userId?: string
  }

  type PictureByBatchRequest = {
    count?: number
    picName?: string
    searchText?: string
  }

  type PictureEditRequest = {
    category?: string
    id?: string
    introduction?: string
    name?: string
    submitReview?: boolean
    submissionRequestId?: string
    tags?: string[]
  }

  type PictureQueryRequest = {
    category?: string
    current?: number
    id?: string
    introduction?: string
    isDraft?: number
    name?: string
    nullSpaceId?: boolean
    pageSize?: number
    picFormat?: string
    picHeight?: number
    picScale?: number
    picSize?: number
    picWidth?: number
    reviewMessage?: string
    reviewStatus?: number
    reviewerId?: string
    riskLevel?: string
    detectionStatus?: number
    searchText?: string
    sortField?: string
    sortOrder?: string
    spaceId?: string
    tags?: string[]
    userId?: string
  }

  type PictureReviewRequest = {
    id?: string
    taskId?: string
    reviewMessage?: string
    reviewStatus?: number
    submissionId?: string
  }

  type PictureTagCategory = {
    categoryList?: string[]
    tagList?: string[]
  }

  type PictureUpdateRequest = {
    category?: string
    id?: string
    introduction?: string
    name?: string
    tags?: string[]
  }

  type PictureUploadRequest = {
    id?: string
    picName?: string
    spaceId?: string
    url?: string
  }

  type PictureSubmitRequest = {
    pictureId?: string
    requestId?: string
  }

  type PictureVO = {
    category?: string
    createTime?: string
    editTime?: string
    id?: string
    introduction?: string
    isDraft?: number
    name?: string
    permissionList?: string[]
    picColor?: string
    picFormat?: string
    picHeight?: number
    picScale?: number
    picSize?: number
    picWidth?: number
    reviewMessage?: string
    reviewStatus?: number
    revision?: number
    riskLevel?: string
    detectionStatus?: number
    detectionReason?: string
    detectionAt?: string
    autoReviewed?: number
    spaceId?: string
    tags?: string[]
    thumbnailUrl?: string
    updateTime?: string
    url?: string
    user?: UserVO
    userId?: string
  }

  type PictureSubmissionVO = {
    id?: string
    pictureId?: string
    requestId?: string
    version?: number
    pictureRevision?: number
    status?: number
    snapshotName?: string
    snapshotUrl?: string
    snapshotIntroduction?: string
    snapshotCategory?: string
    snapshotTags?: string
    submittedBy?: string
    submittedByName?: string
    submittedAt?: string
    reviewerId?: string
    reviewerName?: string
    reviewedAt?: string
    reviewMessage?: string
    riskLevel?: string
    detectionStatus?: number
    detectionReason?: string
    detectionAt?: string
    autoReviewed?: number
  }

  type PictureRecognitionVO = {
    description?: string
    tags?: string[]
    category?: string
  }

  type PictureRecognizeRequest = {
    pictureId?: string
    url?: string
  }

  type Space = {
    createTime?: string
    editTime?: string
    id?: string
    isDelete?: number
    maxCount?: number
    maxSize?: number
    spaceLevel?: number
    spaceName?: string
    spaceType?: number
    totalCount?: number
    totalSize?: number
    updateTime?: string
    userId?: string
  }

  type SpaceAddRequest = {
    spaceLevel?: number
    spaceName?: string
    spaceType?: number
  }

  type SpaceEditRequest = {
    id?: string
    spaceLevel?: number
    spaceName?: string
  }

  type SpaceLevel = {
    maxCount?: number
    maxSize?: number
    text?: string
    value?: number
  }

  type SpaceQueryRequest = {
    current?: number
    id?: string
    pageSize?: number
    sortField?: string
    sortOrder?: string
    spaceLevel?: number
    spaceName?: string
    spaceType?: number
    userId?: string
  }

  type SpaceUpdateRequest = {
    id?: string
    maxCount?: number
    maxSize?: number
    spaceLevel?: number
    spaceName?: string
  }

  type SpaceUser = {
    createTime?: string
    id?: string
    spaceId?: string
    spaceRole?: string
    updateTime?: string
    userId?: string
  }

  type SpaceUserAddRequest = {
    spaceId?: string
    spaceRole?: string
    userId?: string
  }

  type SpaceUserEditRequest = {
    id?: string
    spaceRole?: string
  }

  type SpaceUserQueryRequest = {
    id?: string
    spaceId?: string
    spaceRole?: string
    userId?: string
  }

  type SpaceUserVO = {
    createTime?: string
    id?: string
    space?: SpaceVO
    spaceId?: string
    spaceRole?: string
    updateTime?: string
    user?: UserVO
    userId?: string
  }

  type SpaceVO = {
    createTime?: string
    editTime?: string
    id?: string
    maxCount?: number
    maxSize?: number
    permissionList?: string[]
    spaceLevel?: number
    spaceName?: string
    spaceType?: number
    totalCount?: number
    totalSize?: number
    updateTime?: string
    user?: UserVO
    userId?: string
  }

  type TaskMetrics = {
    failed?: number
    succeeded?: number
    total?: number
  }

  type uploadPictureUsingPOSTParams = {
    id?: string
    picName?: string
    spaceId?: string
    url?: string
  }

  type User = {
    createTime?: string
    editTime?: string
    id?: string
    inviteUser?: number
    isDelete?: number
    shareCode?: string
    updateTime?: string
    userAccount?: string
    userAvatar?: string
    userName?: string
    userPassword?: string
    userProfile?: string
    userRole?: string
    vipCode?: string
    vipExpireTime?: string
    vipNumber?: number
  }

  type UserProfileUpdateRequest = {
    userName?: string
    userAvatar?: string
    userProfile?: string
  }

  type UserAddRequest = {
    userAccount?: string
    userAvatar?: string
    userName?: string
    userProfile?: string
    userRole?: string
  }

  type UserLoginRequest = {
    userAccount?: string
    userPassword?: string
  }

  type UserQueryRequest = {
    current?: number
    id?: string
    pageSize?: number
    sortField?: string
    sortOrder?: string
    userAccount?: string
    userName?: string
    userProfile?: string
    userRole?: string
  }

  type UserRegisterRequest = {
    checkPassword?: string
    userAccount?: string
    userPassword?: string
  }

  type UserUpdateRequest = {
    id?: string
    userAvatar?: string
    userName?: string
    userProfile?: string
    userRole?: string
  }

  type BaseResponsePagePictureMatchVO_ = {
    code?: number
    data?: PagePictureMatchVO_
    message?: string
  }

  type BaseResponseListPictureMatchVO_ = {
    code?: number
    data?: PictureMatchVO[]
    message?: string
  }

  type BaseResponseGraphRecommendationVO_ = {
    code?: number
    data?: GraphRecommendationVO
    message?: string
  }

  type BaseResponseGraphExploreVO_ = {
    code?: number
    data?: GraphExploreVO
    message?: string
  }

  type BaseResponsePageVectorIndexVO_ = {
    code?: number
    data?: PageVectorIndexVO_
    message?: string
  }

  type BaseResponsePageGraphSyncVO_ = {
    code?: number
    data?: PageGraphSyncVO_
    message?: string
  }

  type PagePictureMatchVO_ = {
    current?: number
    pages?: number
    records?: PictureMatchVO[]
    size?: number
    total?: number
  }

  type PageVectorIndexVO_ = {
    current?: number
    pages?: number
    records?: VectorIndexVO[]
    size?: number
    total?: number
  }

  type PageGraphSyncVO_ = {
    current?: number
    pages?: number
    records?: GraphSyncVO[]
    size?: number
    total?: number
  }

  type KeywordSearchRequest = {
    searchText?: string
    keyword?: string
    category?: string
    tags?: string[]
    spaceId?: string
    current?: number
    pageSize?: number
  }

  type SemanticSearchRequest = {
    query?: string
    searchText?: string
    spaceId?: string
    aiEnabled?: boolean
    category?: string
    tags?: string[]
    current?: number
    pageSize?: number
  }

  type SimilarSearchRequest = {
    pictureId?: string
    spaceId?: string
    category?: string
    tags?: string[]
    current?: number
    pageSize?: number
    limit?: number
  }

  type PictureMatchVO = {
    picture?: PictureVO
    pictureId?: string
    score?: number
    similarity?: number
    matchReason?: string
    reason?: string
    category?: string
    sharedTags?: string[]
    highlight?: string
  }

  type GraphPictureMatchVO = {
    picture?: PictureVO
    sharedTags?: string[]
    sharedCategories?: string[]
    score?: number
    reason?: string
  }

  type GraphTagCountVO = {
    key?: string
    name?: string
    count?: number
    type?: string
  }

  type GraphRecommendationVO = {
    records?: GraphPictureMatchVO[]
    message?: string
  }

  type GraphExploreTagVO = {
    name?: string
    tag?: string
    count?: number
    relatedTags?: string[]
    relatedTagNames?: string[]
  }

  type GraphExploreRequest = {
    tags?: string[]
    category?: string
    orientation?: string
    spaceId?: string
    current?: number
    pageSize?: number
  }

  type GraphExploreVO = {
    records?: GraphPictureMatchVO[]
    relatedTags?: GraphTagCountVO[]
    relatedCategories?: GraphTagCountVO[]
    current?: number
    pageSize?: number
    total?: number
    message?: string
    truncated?: boolean
  }

  type VectorIndexVO = {
    id?: string
    pictureId?: string
    picture?: PictureVO
    spaceId?: string
    spaceName?: string
    revision?: number
    model?: string
    modelVersion?: string
    status?: string
    error?: string
    updatedAt?: string
    updatedTime?: string
    createTime?: string
  }

  type GraphSyncVO = {
    pictureId?: string
    pictureName?: string
    spaceId?: string
    spaceName?: string
    picture?: PictureVO
    desiredRevision?: number
    processedRevision?: number
    revision?: number
    status?: string
    statusText?: string
    error?: string
    errorMessage?: string
    updateTime?: string
    updatedAt?: string
    updatedTime?: string
    stale?: boolean
    relationCount?: number
    tags?: string[]
    category?: string
  }

  type VectorIndexQueryRequest = {
    current?: number
    pageSize?: number
    status?: string
    spaceId?: string
    modelVersion?: string
    searchText?: string
  }

  type GraphSyncQueryRequest = {
    current?: number
    pageSize?: number
    status?: string
    spaceId?: string
    searchText?: string
  }

  type IndexBatchRequest = {
    pictureIds?: Array<string | number>
    pictureId?: string | number
    force?: boolean
  }
  type UserVO = {
    createTime?: string
    id?: string
    updateTime?: string
    userAccount?: string
    userAvatar?: string
    userName?: string
    userProfile?: string
    userRole?: string
  }

  type PictureReviewTimelineEventVO = {
    eventId?: string
    kind?: string
    title?: string
    description?: string
    status?: string
    submissionVersion?: number
    actorName?: string
    decision?: string
    occurredAt?: string
    finishedAt?: string
  }

  type PictureReviewEngineEventVO = {
    id?: string
    nodeKey?: string
    nodeName?: string
    nodeType?: string
    status?: string
    assignee?: string
    startedAt?: string
    endedAt?: string
  }

  type PictureReviewWorkflowVO = {
    pictureId?: string
    pictureName?: string
    pictureUrl?: string
    thumbnailUrl?: string
    workflowId?: string
    processInstanceId?: string
    status?: string
    statusText?: string
    syncStatus?: string
    syncError?: string
    currentTaskId?: string
    currentNodeKey?: string
    currentNodeName?: string
    currentSubmissionId?: string
    roundNo?: number
    resubmitCount?: number
    maxResubmitCount?: number
    startedAt?: string
    endedAt?: string
    engineAvailable?: boolean
    availableActions?: string[]
    events?: API.PictureReviewTimelineEventVO[]
    engineEvents?: API.PictureReviewEngineEventVO[]
  }

  type PictureReviewSummaryVO = {
    pendingReview?: number
    waitingResubmit?: number
    completedToday?: number
    syncFailed?: number
  }

  type PictureReviewTodoVO = {
    workflowId?: string
    pictureId?: string
    pictureName?: string
    thumbnailUrl?: string
    submissionId?: string
    submissionVersion?: number
    submitterName?: string
    submittedAt?: string
    riskLevel?: string
    detectionReason?: string
    currentNodeKey?: string
    currentNodeName?: string
    currentTaskId?: string
    resubmitCount?: number
    maxResubmitCount?: number
    syncStatus?: string
    waitingMinutes?: number
  }

  type PictureReviewTodoPageVO = {
    total?: number
    current?: number
    pageSize?: number
    summary?: API.PictureReviewSummaryVO
    records?: API.PictureReviewTodoVO[]
  }
}
